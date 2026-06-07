package com.example.lifeassistant.module.todo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TodoUpdateRequest {

    @Size(max = 100)
    private String title;

    @Size(max = 1000)
    private String description;

    private LocalDateTime dueTime;

    private String status;

    @Min(1)
    @Max(5)
    private Integer priority;
}
