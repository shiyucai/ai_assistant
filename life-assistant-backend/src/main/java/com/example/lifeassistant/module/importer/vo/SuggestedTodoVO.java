package com.example.lifeassistant.module.importer.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SuggestedTodoVO {

    private String title;
    private String description;
    private LocalDateTime dueTime;
    private Integer priority;
}
