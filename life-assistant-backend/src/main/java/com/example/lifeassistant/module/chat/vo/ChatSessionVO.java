package com.example.lifeassistant.module.chat.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ChatSessionVO {

    private Long id;
    private String title;
    private String sessionType;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createTime;
}
