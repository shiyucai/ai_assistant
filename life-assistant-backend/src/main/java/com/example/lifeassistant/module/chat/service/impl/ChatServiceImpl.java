package com.example.lifeassistant.module.chat.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.lifeassistant.auth.UserContext;
import com.example.lifeassistant.common.BusinessException;
import com.example.lifeassistant.common.ErrorCode;
import com.example.lifeassistant.module.bill.dto.BillCreateRequest;
import com.example.lifeassistant.module.bill.service.BillService;
import com.example.lifeassistant.module.calendar.dto.CalendarCreateRequest;
import com.example.lifeassistant.module.calendar.service.CalendarEventService;
import com.example.lifeassistant.module.chat.dto.ChatSendRequest;
import com.example.lifeassistant.module.chat.entity.ChatMessage;
import com.example.lifeassistant.module.chat.entity.ChatSession;
import com.example.lifeassistant.module.chat.llm.DeepSeekClient;
import com.example.lifeassistant.module.chat.llm.DeepSeekClient.DeepSeekMessage;
import com.example.lifeassistant.module.chat.mapper.ChatMessageMapper;
import com.example.lifeassistant.module.chat.mapper.ChatSessionMapper;
import com.example.lifeassistant.module.chat.service.ChatService;
import com.example.lifeassistant.module.chat.vo.ChatMessageVO;
import com.example.lifeassistant.module.chat.vo.ChatReplyVO;
import com.example.lifeassistant.module.chat.vo.ChatSessionVO;
import com.example.lifeassistant.module.todo.dto.TodoCreateRequest;
import com.example.lifeassistant.module.todo.service.TodoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final String ROLE_USER = "USER";
    private static final String ROLE_ASSISTANT = "ASSISTANT";
    private static final String SESSION_TYPE_AGENT = "AGENT";
    private static final String LOCAL_MODEL = "local-rules";
    private static final Pattern DATE_TIME_PATTERN = Pattern.compile("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}");

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final TodoService todoService;
    private final CalendarEventService calendarEventService;
    private final BillService billService;
    private final DeepSeekClient deepSeekClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatReplyVO send(ChatSendRequest request) {
        Long userId = UserContext.getUserId();
        ChatSession session = getOrCreateSession(userId, request);
        ChatMessage userMessage = saveMessage(userId, session.getId(), ROLE_USER, request.getContent(), null);
        AssistantAnswer answer = buildAnswer(session.getId(), request.getContent());
        ChatMessage assistantMessage = saveMessage(userId, session.getId(), ROLE_ASSISTANT, answer.content(), answer.modelName());

        session.setLastMessageAt(LocalDateTime.now());
        chatSessionMapper.updateById(session);

        return ChatReplyVO.builder()
                .session(toSessionVO(session))
                .userMessage(toMessageVO(userMessage))
                .assistantMessage(toMessageVO(assistantMessage))
                .build();
    }

    @Override
    public List<ChatSessionVO> listSessions() {
        Long userId = UserContext.getUserId();
        return chatSessionMapper.selectList(Wrappers.<ChatSession>lambdaQuery()
                        .eq(ChatSession::getUserId, userId)
                        .orderByDesc(ChatSession::getLastMessageAt)
                        .orderByDesc(ChatSession::getId))
                .stream()
                .map(this::toSessionVO)
                .toList();
    }

    @Override
    public List<ChatMessageVO> listMessages(Long sessionId) {
        Long userId = UserContext.getUserId();
        ensureSessionOwner(userId, sessionId);
        return chatMessageMapper.selectList(Wrappers.<ChatMessage>lambdaQuery()
                        .eq(ChatMessage::getUserId, userId)
                        .eq(ChatMessage::getSessionId, sessionId)
                        .orderByAsc(ChatMessage::getId))
                .stream()
                .map(this::toMessageVO)
                .toList();
    }

    private ChatSession getOrCreateSession(Long userId, ChatSendRequest request) {
        if (request.getSessionId() != null) {
            return ensureSessionOwner(userId, request.getSessionId());
        }

        ChatSession session = new ChatSession();
        session.setUserId(userId);
        session.setTitle(buildTitle(request.getContent()));
        session.setSessionType(SESSION_TYPE_AGENT);
        session.setLastMessageAt(LocalDateTime.now());
        chatSessionMapper.insert(session);
        return session;
    }

    private ChatSession ensureSessionOwner(Long userId, Long sessionId) {
        ChatSession session = chatSessionMapper.selectOne(Wrappers.<ChatSession>lambdaQuery()
                .eq(ChatSession::getId, sessionId)
                .eq(ChatSession::getUserId, userId));
        if (session == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        return session;
    }

    private ChatMessage saveMessage(Long userId, Long sessionId, String role, String content, String modelName) {
        ChatMessage message = new ChatMessage();
        message.setUserId(userId);
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setModelName(modelName);
        message.setTokenCount(Math.max(1, content.length() / 2));
        chatMessageMapper.insert(message);
        return message;
    }

    private AssistantAnswer buildAnswer(Long sessionId, String content) {
        Optional<String> localActionAnswer = tryLocalAction(content);
        if (localActionAnswer.isPresent()) {
            return new AssistantAnswer(localActionAnswer.get(), LOCAL_MODEL);
        }

        if (deepSeekClient.available()) {
            try {
                Optional<String> deepSeekAnswer = deepSeekClient.chat(buildDeepSeekMessages(sessionId));
                if (deepSeekAnswer.isPresent()) {
                    return new AssistantAnswer(deepSeekAnswer.get(), deepSeekClient.modelName());
                }
            } catch (RuntimeException ex) {
                return new AssistantAnswer("DeepSeek 调用失败，已切换到本地助手。\n\n" + localHelp(), LOCAL_MODEL);
            }
        }

        return new AssistantAnswer(localHelp(), LOCAL_MODEL);
    }

    private List<DeepSeekMessage> buildDeepSeekMessages(Long sessionId) {
        List<DeepSeekMessage> messages = new ArrayList<>();
        messages.add(new DeepSeekMessage("system", """
                你是一个中文生活助手，帮助用户管理待办、日程、账单和日常规划。
                回答要简洁、具体、可执行。
                如果用户要创建真实待办、日程或账单，请提示他们使用这些格式：
                待办: 标题 2026-06-06T18:00
                日程: 标题 | 2026-06-06T20:00 | 2026-06-06T21:00 | 地点
                支出: 餐饮 38.5
                收入: 工资 12000
                不要声称已经写入数据库，除非用户使用了上述命令格式。
                """));

        List<ChatMessage> history = chatMessageMapper.selectList(Wrappers.<ChatMessage>lambdaQuery()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByDesc(ChatMessage::getId)
                .last("LIMIT 12"));
        for (int i = history.size() - 1; i >= 0; i--) {
            ChatMessage message = history.get(i);
            String role = ROLE_USER.equals(message.getRole()) ? "user" : "assistant";
            messages.add(new DeepSeekMessage(role, message.getContent()));
        }
        return messages;
    }

    private Optional<String> tryLocalAction(String content) {
        String text = content.trim();
        try {
            if (startsWithAny(text, "待办:", "待办：", "todo:", "TODO:") || text.contains("新增待办")) {
                return Optional.of(createTodo(text));
            }
            if (startsWithAny(text, "日程:", "日程：", "calendar:", "CALENDAR:") || text.contains("新增日程")) {
                return Optional.of(createCalendar(text));
            }
            if (startsWithAny(text, "支出:", "支出：", "收入:", "收入：", "bill:", "BILL:")) {
                return Optional.of(createBill(text));
            }
            return Optional.empty();
        } catch (RuntimeException ex) {
            return Optional.of("我识别到了指令，但执行失败：" + ex.getMessage());
        }
    }

    private String localHelp() {
        return "我可以和你聊天。要让我真实写入数据，请使用这些指令：\n"
                + "1. 待办: 买菜 2026-06-06T18:00\n"
                + "2. 日程: 项目复盘 | 2026-06-06T20:00 | 2026-06-06T21:00 | 线上\n"
                + "3. 支出: 餐饮 38.5 或 收入: 工资 12000";
    }

    private String createTodo(String text) {
        String payload = stripCommand(text, "待办:", "待办：", "todo:", "TODO:", "新增待办");
        LocalDateTime dueTime = firstDateTime(payload);
        String title = DATE_TIME_PATTERN.matcher(payload).replaceAll("").trim();
        if (!StringUtils.hasText(title)) {
            title = "新待办";
        }

        TodoCreateRequest request = new TodoCreateRequest();
        request.setTitle(limit(title, 100));
        request.setDueTime(dueTime);
        request.setPriority(3);
        todoService.create(request);

        return "已创建待办：" + request.getTitle() + (dueTime == null ? "" : "，截止时间 " + dueTime);
    }

    private String createCalendar(String text) {
        String payload = stripCommand(text, "日程:", "日程：", "calendar:", "CALENDAR:", "新增日程");
        String[] parts = payload.split("\\|");
        if (parts.length < 3) {
            return "日程格式需要是：日程: 标题 | 2026-06-06T20:00 | 2026-06-06T21:00 | 地点";
        }

        LocalDateTime start = parseDateTime(parts[1].trim());
        LocalDateTime end = parseDateTime(parts[2].trim());
        CalendarCreateRequest request = new CalendarCreateRequest();
        request.setTitle(limit(parts[0].trim(), 100));
        request.setStartTime(start);
        request.setEndTime(end);
        request.setLocation(parts.length >= 4 ? limit(parts[3].trim(), 128) : null);
        calendarEventService.create(request);

        return "已创建日程：" + request.getTitle() + "，时间 " + start + " - " + end;
    }

    private String createBill(String text) {
        boolean income = startsWithAny(text, "收入:", "收入：") || text.contains("收入");
        String payload = stripCommand(text, "支出:", "支出：", "收入:", "收入：", "bill:", "BILL:");
        String[] parts = payload.trim().split("\\s+");
        if (parts.length < 2) {
            return "账单格式需要是：支出: 餐饮 38.5 或 收入: 工资 12000";
        }

        BillCreateRequest request = new BillCreateRequest();
        request.setBillDate(LocalDate.now());
        request.setCategory(limit(parts[0], 32));
        request.setAmount(new BigDecimal(parts[1]));
        request.setType(income ? "INCOME" : "EXPENSE");
        billService.create(request);

        return "已创建" + (income ? "收入" : "支出") + "账单：" + request.getCategory() + " " + request.getAmount();
    }

    private boolean startsWithAny(String text, String... prefixes) {
        for (String prefix : prefixes) {
            if (text.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private String stripCommand(String text, String... commands) {
        String result = text.trim();
        for (String command : commands) {
            if (result.startsWith(command)) {
                return result.substring(command.length()).trim();
            }
        }
        return result.replace("新增待办", "").replace("新增日程", "").trim();
    }

    private LocalDateTime firstDateTime(String text) {
        Matcher matcher = DATE_TIME_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        return parseDateTime(matcher.group());
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "时间格式必须是 2026-06-06T20:00");
        }
    }

    private String buildTitle(String content) {
        String compact = content.trim().replaceAll("\\s+", " ");
        return limit(StringUtils.hasText(compact) ? compact : "新会话", 30);
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private ChatSessionVO toSessionVO(ChatSession session) {
        return ChatSessionVO.builder()
                .id(session.getId())
                .title(session.getTitle())
                .sessionType(session.getSessionType())
                .lastMessageAt(session.getLastMessageAt())
                .createTime(session.getCreateTime())
                .build();
    }

    private ChatMessageVO toMessageVO(ChatMessage message) {
        return ChatMessageVO.builder()
                .id(message.getId())
                .sessionId(message.getSessionId())
                .role(message.getRole())
                .content(message.getContent())
                .modelName(message.getModelName())
                .createTime(message.getCreateTime())
                .build();
    }

    private record AssistantAnswer(String content, String modelName) {
    }
}
