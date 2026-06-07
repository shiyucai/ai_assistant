package com.example.lifeassistant.module.chat.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ChatReplyVO {

    private ChatSessionVO session;
    private ChatMessageVO userMessage;
    private ChatMessageVO assistantMessage;
}
