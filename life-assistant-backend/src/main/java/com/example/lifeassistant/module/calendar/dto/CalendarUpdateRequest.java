package com.example.lifeassistant.module.calendar.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CalendarUpdateRequest {

    @Size(max = 100)
    private String title;

    @Size(max = 1000)
    private String description;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    @Size(max = 128)
    private String location;

    private LocalDateTime remindTime;

    private String status;
}
