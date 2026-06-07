package com.example.lifeassistant.module.chat.service;

import com.example.lifeassistant.module.chat.dto.ChatSendRequest;
import com.example.lifeassistant.module.chat.vo.ChatMessageVO;
import com.example.lifeassistant.module.chat.vo.ChatReplyVO;
import com.example.lifeassistant.module.chat.vo.ChatSessionVO;

import java.util.List;

public interface ChatService {

    ChatReplyVO send(ChatSendRequest request);

    List<ChatSessionVO> listSessions();

    List<ChatMessageVO> listMessages(Long sessionId);
}
