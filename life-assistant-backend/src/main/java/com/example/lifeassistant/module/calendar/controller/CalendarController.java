package com.example.lifeassistant.module.calendar.controller;

import com.example.lifeassistant.common.Result;
import com.example.lifeassistant.module.calendar.dto.CalendarCreateRequest;
import com.example.lifeassistant.module.calendar.dto.CalendarUpdateRequest;
import com.example.lifeassistant.module.calendar.service.CalendarEventService;
import com.example.lifeassistant.module.calendar.vo.CalendarEventVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/calendar")
@RequiredArgsConstructor
public class CalendarController {

    private final CalendarEventService calendarEventService;

    @PostMapping
    public Result<CalendarEventVO> create(@Valid @RequestBody CalendarCreateRequest request) {
        return Result.success(calendarEventService.create(request));
    }

    @GetMapping("/today")
    public Result<List<CalendarEventVO>> today() {
        return Result.success(calendarEventService.today());
    }

    @GetMapping("/day")
    public Result<List<CalendarEventVO>> day(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return Result.success(calendarEventService.day(date));
    }

    @GetMapping("/month")
    public Result<List<CalendarEventVO>> month(@RequestParam String month) {
        return Result.success(calendarEventService.month(YearMonth.parse(month)));
    }

    @PutMapping("/{id}")
    public Result<CalendarEventVO> update(@PathVariable Long id, @Valid @RequestBody CalendarUpdateRequest request) {
        return Result.success(calendarEventService.updateMine(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        calendarEventService.deleteMine(id);
        return Result.success();
    }
}
