package com.example.lifeassistant.module.calendar.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.lifeassistant.module.calendar.dto.CalendarCreateRequest;
import com.example.lifeassistant.module.calendar.dto.CalendarUpdateRequest;
import com.example.lifeassistant.module.calendar.entity.CalendarEvent;
import com.example.lifeassistant.module.calendar.vo.CalendarEventVO;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface CalendarEventService extends IService<CalendarEvent> {

    CalendarEventVO create(CalendarCreateRequest request);

    List<CalendarEventVO> today();

    List<CalendarEventVO> day(LocalDate date);

    List<CalendarEventVO> month(YearMonth month);

    CalendarEventVO updateMine(Long id, CalendarUpdateRequest request);

    void deleteMine(Long id);
}
