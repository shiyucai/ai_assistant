package com.example.lifeassistant.module.chat.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ChatMessageVO {

    private Long id;
    private Long sessionId;
    private String role;
    private String content;
    private String modelName;
    private LocalDateTime createTime;
}
