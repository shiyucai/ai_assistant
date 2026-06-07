package com.example.lifeassistant.module.chat.controller;

import com.example.lifeassistant.common.Result;
import com.example.lifeassistant.module.chat.dto.ChatSendRequest;
import com.example.lifeassistant.module.chat.service.ChatService;
import com.example.lifeassistant.module.chat.vo.ChatMessageVO;
import com.example.lifeassistant.module.chat.vo.ChatReplyVO;
import com.example.lifeassistant.module.chat.vo.ChatSessionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/send")
    public Result<ChatReplyVO> send(@Valid @RequestBody ChatSendRequest request) {
        return Result.success(chatService.send(request));
    }

    @GetMapping("/sessions")
    public Result<List<ChatSessionVO>> sessions() {
        return Result.success(chatService.listSessions());
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<ChatMessageVO>> messages(@PathVariable Long sessionId) {
        return Result.success(chatService.listMessages(sessionId));
    }
}
