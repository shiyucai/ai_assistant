package com.example.lifeassistant.module.calendar.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.lifeassistant.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("calendar_event")
public class CalendarEvent extends BaseEntity {

    private Long userId;
    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String location;
    private LocalDateTime remindTime;
    private String status;
}
