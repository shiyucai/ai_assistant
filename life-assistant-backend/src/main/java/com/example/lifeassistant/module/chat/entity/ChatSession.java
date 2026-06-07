package com.example.lifeassistant.module.chat.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.lifeassistant.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_session")
public class ChatSession extends BaseEntity {

    private Long userId;
    private String title;
    private String sessionType;
    private LocalDateTime lastMessageAt;
}
