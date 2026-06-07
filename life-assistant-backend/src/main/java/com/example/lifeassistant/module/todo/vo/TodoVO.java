package com.example.lifeassistant.module.todo.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class TodoVO {

    private Long id;
    private String title;
    private String description;
    private LocalDateTime dueTime;
    private String status;
    private Integer priority;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
