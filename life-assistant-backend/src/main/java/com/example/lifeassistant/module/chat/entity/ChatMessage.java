package com.example.lifeassistant.module.chat.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.lifeassistant.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_message")
public class ChatMessage extends BaseEntity {

    private Long userId;
    private Long sessionId;
    private String role;
    private String content;
    private String modelName;
    private Integer tokenCount;
}
