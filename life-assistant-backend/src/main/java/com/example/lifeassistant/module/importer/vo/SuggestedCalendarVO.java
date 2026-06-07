package com.example.lifeassistant.module.importer.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SuggestedCalendarVO {

    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String location;
}
