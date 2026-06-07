package com.example.lifeassistant.module.todo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.lifeassistant.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("todo")
public class Todo extends BaseEntity {

    private Long userId;
    private String title;
    private String description;
    private LocalDateTime dueTime;
    private String status;
    private Integer priority;
}
