package com.example.lifeassistant.module.importer.service.impl;

import com.example.lifeassistant.common.BusinessException;
import com.example.lifeassistant.common.ErrorCode;
import com.example.lifeassistant.module.bill.dto.BillCreateRequest;
import com.example.lifeassistant.module.bill.service.BillService;
import com.example.lifeassistant.module.calendar.dto.CalendarCreateRequest;
import com.example.lifeassistant.module.calendar.service.CalendarEventService;
import com.example.lifeassistant.module.chat.llm.DeepSeekClient;
import com.example.lifeassistant.module.chat.llm.DeepSeekClient.DeepSeekMessage;
import com.example.lifeassistant.module.importer.dto.AnalyzeTextRequest;
import com.example.lifeassistant.module.importer.service.ImportAnalysisService;
import com.example.lifeassistant.module.importer.service.OcrTextExtractor;
import com.example.lifeassistant.module.importer.vo.ImportAnalysisVO;
import com.example.lifeassistant.module.importer.vo.SuggestedBillVO;
import com.example.lifeassistant.module.importer.vo.SuggestedCalendarVO;
import com.example.lifeassistant.module.importer.vo.SuggestedTodoVO;
import com.example.lifeassistant.module.todo.dto.TodoCreateRequest;
import com.example.lifeassistant.module.todo.service.TodoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ImportAnalysisServiceImpl implements ImportAnalysisService {

    private static final int MAX_ANALYSIS_CHARS = 18000;
    private static final int MAX_FILE_TEXT_CHARS = 20000;
    private static final int MIN_PDF_TEXT_CHARS_BEFORE_OCR = 30;

    private final DeepSeekClient deepSeekClient;
    private final ObjectMapper objectMapper;
    private final TodoService todoService;
    private final CalendarEventService calendarEventService;
    private final BillService billService;
    private final OcrTextExtractor ocrTextExtractor;
    private final Tika tika = new Tika();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportAnalysisVO analyzeText(AnalyzeTextRequest request) {
        return analyze(request.getContent(), request.getSourceName(), Boolean.TRUE.equals(request.getAutoApply()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportAnalysisVO analyzeFile(MultipartFile file, String description, Boolean autoApply) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "文件不能为空");
        }

        String sourceName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "uploaded-file";
        String content = extractFileText(file, description);
        return analyze(content, sourceName, Boolean.TRUE.equals(autoApply));
    }

    private ImportAnalysisVO analyze(String rawContent, String sourceName, boolean autoApply) {
        if (!StringUtils.hasText(rawContent)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "分析内容不能为空");
        }
        if (!deepSeekClient.available()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "DeepSeek API Key 未配置，无法进行智能分析");
        }

        String content = limit(rawContent.trim(), MAX_ANALYSIS_CHARS);
        String answer = deepSeekClient.chat(List.of(
                new DeepSeekMessage("system", buildSystemPrompt()),
                new DeepSeekMessage("user", buildUserPrompt(content, sourceName))
        )).orElseThrow(() -> new BusinessException(ErrorCode.SYSTEM_ERROR, "DeepSeek 未返回分析结果"));

        ImportAnalysisVO analysis = parseAnalysis(answer);
        analysis.setSourceName(sourceName);
        analysis.setModelName(deepSeekClient.modelName());
        normalizeLists(analysis);

        if (autoApply) {
            applySuggestions(analysis);
            analysis.setAutoApplied(true);
        }
        return analysis;
    }

    private String extractFileText(MultipartFile file, String description) {
        if (ocrTextExtractor.isImage(file)) {
            String ocrText = ocrTextExtractor.extractImageText(file);
            String recognizedText = StringUtils.hasText(ocrText) ? "用户上传了一张图片，OCR 识别文字：\n" + ocrText : "";
            String text = joinText(description, recognizedText);
            if (!StringUtils.hasText(text)) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "未能从图片中识别到文字内容，请补充说明后重试");
            }
            return text;
        }

        try {
            String text = tika.parseToString(file.getInputStream(), new Metadata(), MAX_FILE_TEXT_CHARS);
            if (ocrTextExtractor.isPdf(file) && visibleLength(text) < MIN_PDF_TEXT_CHARS_BEFORE_OCR) {
                String ocrText = ocrTextExtractor.extractPdfText(file);
                String recognizedText = StringUtils.hasText(ocrText) ? "PDF OCR 识别文字：\n" + ocrText : "";
                text = joinText(text, recognizedText);
            }
            text = joinText(description, text);
            if (!StringUtils.hasText(text)) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "未能从文件中提取或识别到文本内容");
            }
            return text;
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件读取失败");
        } catch (TikaException ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件解析失败：" + ex.getMessage());
        } catch (RuntimeException ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件解析失败：" + ex.getMessage());
        }
    }

    private String joinText(String first, String second) {
        boolean hasFirst = StringUtils.hasText(first);
        boolean hasSecond = StringUtils.hasText(second);
        if (hasFirst && hasSecond) {
            return first.trim() + "\n\n" + second.trim();
        }
        if (hasFirst) {
            return first.trim();
        }
        return hasSecond ? second.trim() : "";
    }

    private int visibleLength(String value) {
        if (!StringUtils.hasText(value)) {
            return 0;
        }
        return value.replaceAll("\\s+", "").length();
    }

    private String buildSystemPrompt() {
        return """
                你是一个生活助手信息抽取器。
                任务：从用户给出的文字或文档内容中提取需要写入生活助手的数据，包括待办、日程、账单。
                今天日期是 %s。
                只输出一个 JSON 对象，不要 Markdown，不要解释。
                字段必须符合：
                {
                  "summary": "不超过80字的摘要",
                  "todos": [{"title":"", "description":"", "dueTime":"2026-06-06T18:00:00 或 null", "priority":1-5}],
                  "calendars": [{"title":"", "description":"", "startTime":"2026-06-06T20:00:00", "endTime":"2026-06-06T21:00:00", "location":""}],
                  "bills": [{"billDate":"2026-06-06", "category":"餐饮", "amount":38.5, "type":"EXPENSE 或 INCOME", "merchant":"", "paymentMethod":"", "note":""}],
                  "warnings": ["无法确定时间、金额或内容时写在这里"]
                }
                规则：
                1. 没有明确执行动作的闲聊不要生成待办或日程。
                2. 日程必须有明确开始和结束时间；只有截止时间的事项放入 todos。
                3. 账单必须有金额；支出 type=EXPENSE，收入 type=INCOME。
                4. 日期时间统一使用 ISO 格式，不确定就写 null 或放入 warnings。
                """.formatted(LocalDate.now());
    }

    private String buildUserPrompt(String content, String sourceName) {
        return "来源：" + (StringUtils.hasText(sourceName) ? sourceName : "text") + "\n\n内容：\n" + content;
    }

    private ImportAnalysisVO parseAnalysis(String answer) {
        String json = extractJson(answer);
        try {
            return objectMapper.readValue(json, ImportAnalysisVO.class);
        } catch (IOException ex) {
            ImportAnalysisVO fallback = new ImportAnalysisVO();
            fallback.setSummary("模型返回内容无法解析为结构化结果");
            fallback.setWarnings(new ArrayList<>(List.of("DeepSeek 返回格式解析失败，请换一种更明确的描述重试")));
            return fallback;
        }
    }

    private String extractJson(String value) {
        String text = value.trim();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?", "").replaceFirst("```$", "").trim();
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return text;
    }

    private void normalizeLists(ImportAnalysisVO analysis) {
        if (analysis.getTodos() == null) {
            analysis.setTodos(new ArrayList<>());
        }
        if (analysis.getCalendars() == null) {
            analysis.setCalendars(new ArrayList<>());
        }
        if (analysis.getBills() == null) {
            analysis.setBills(new ArrayList<>());
        }
        if (analysis.getWarnings() == null) {
            analysis.setWarnings(new ArrayList<>());
        }
        if (analysis.getCreatedTodos() == null) {
            analysis.setCreatedTodos(new ArrayList<>());
        }
        if (analysis.getCreatedCalendars() == null) {
            analysis.setCreatedCalendars(new ArrayList<>());
        }
        if (analysis.getCreatedBills() == null) {
            analysis.setCreatedBills(new ArrayList<>());
        }
    }

    private void applySuggestions(ImportAnalysisVO analysis) {
        for (SuggestedTodoVO todo : analysis.getTodos()) {
            if (!StringUtils.hasText(todo.getTitle())) {
                continue;
            }
            TodoCreateRequest request = new TodoCreateRequest();
            request.setTitle(limit(todo.getTitle(), 100));
            request.setDescription(limit(todo.getDescription(), 1000));
            request.setDueTime(todo.getDueTime());
            request.setPriority(todo.getPriority() == null ? 3 : todo.getPriority());
            analysis.getCreatedTodos().add(todoService.create(request));
        }

        for (SuggestedCalendarVO calendar : analysis.getCalendars()) {
            if (!StringUtils.hasText(calendar.getTitle()) || calendar.getStartTime() == null || calendar.getEndTime() == null) {
                continue;
            }
            CalendarCreateRequest request = new CalendarCreateRequest();
            request.setTitle(limit(calendar.getTitle(), 100));
            request.setDescription(limit(calendar.getDescription(), 1000));
            request.setStartTime(calendar.getStartTime());
            request.setEndTime(calendar.getEndTime());
            request.setLocation(limit(calendar.getLocation(), 128));
            analysis.getCreatedCalendars().add(calendarEventService.create(request));
        }

        for (SuggestedBillVO bill : analysis.getBills()) {
            if (!StringUtils.hasText(bill.getCategory()) || bill.getAmount() == null || bill.getBillDate() == null) {
                continue;
            }
            BillCreateRequest request = new BillCreateRequest();
            request.setBillDate(bill.getBillDate());
            request.setCategory(limit(bill.getCategory(), 32));
            request.setAmount(bill.getAmount());
            request.setType(StringUtils.hasText(bill.getType()) ? bill.getType() : "EXPENSE");
            request.setMerchant(limit(bill.getMerchant(), 64));
            request.setPaymentMethod(limit(bill.getPaymentMethod(), 32));
            request.setNote(limit(bill.getNote(), 500));
            analysis.getCreatedBills().add(billService.create(request));
        }
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
