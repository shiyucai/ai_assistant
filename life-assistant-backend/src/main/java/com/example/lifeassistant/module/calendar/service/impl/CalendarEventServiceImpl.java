package com.example.lifeassistant.module.calendar.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.lifeassistant.auth.UserContext;
import com.example.lifeassistant.common.BusinessException;
import com.example.lifeassistant.common.ErrorCode;
import com.example.lifeassistant.module.calendar.dto.CalendarCreateRequest;
import com.example.lifeassistant.module.calendar.dto.CalendarUpdateRequest;
import com.example.lifeassistant.module.calendar.entity.CalendarEvent;
import com.example.lifeassistant.module.calendar.mapper.CalendarEventMapper;
import com.example.lifeassistant.module.calendar.service.CalendarEventService;
import com.example.lifeassistant.module.calendar.vo.CalendarEventVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

@Service
public class CalendarEventServiceImpl extends ServiceImpl<CalendarEventMapper, CalendarEvent> implements CalendarEventService {

    private static final String ACTIVE = "ACTIVE";
    private static final String CANCELLED = "CANCELLED";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CalendarEventVO create(CalendarCreateRequest request) {
        validateTime(request.getStartTime(), request.getEndTime());
        CalendarEvent event = new CalendarEvent();
        event.setUserId(UserContext.getUserId());
        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setStartTime(request.getStartTime());
        event.setEndTime(request.getEndTime());
        event.setLocation(request.getLocation());
        event.setRemindTime(request.getRemindTime());
        event.setStatus(ACTIVE);
        save(event);
        return toVO(event);
    }

    @Override
    public List<CalendarEventVO> today() {
        return day(LocalDate.now());
    }

    @Override
    public List<CalendarEventVO> day(LocalDate date) {
        LocalDateTime start = LocalDateTime.of(date, LocalTime.MIN);
        LocalDateTime end = LocalDateTime.of(date.plusDays(1), LocalTime.MIN);
        return listBetween(start, end);
    }

    @Override
    public List<CalendarEventVO> month(YearMonth month) {
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        return listBetween(start, end);
    }

    private List<CalendarEventVO> listBetween(LocalDateTime start, LocalDateTime end) {
        return lambdaQuery()
                .eq(CalendarEvent::getUserId, UserContext.getUserId())
                .ge(CalendarEvent::getStartTime, start)
                .lt(CalendarEvent::getStartTime, end)
                .orderByAsc(CalendarEvent::getStartTime)
                .list()
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CalendarEventVO updateMine(Long id, CalendarUpdateRequest request) {
        CalendarEvent event = getMine(id);
        if (request.getTitle() != null) {
            event.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            event.setDescription(request.getDescription());
        }
        if (request.getStartTime() != null) {
            event.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            event.setEndTime(request.getEndTime());
        }
        validateTime(event.getStartTime(), event.getEndTime());
        if (request.getLocation() != null) {
            event.setLocation(request.getLocation());
        }
        if (request.getRemindTime() != null) {
            event.setRemindTime(request.getRemindTime());
        }
        if (StringUtils.hasText(request.getStatus())) {
            validateStatus(request.getStatus());
            event.setStatus(request.getStatus());
        }
        updateById(event);
        return toVO(event);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMine(Long id) {
        CalendarEvent event = getMine(id);
        removeById(event.getId());
    }

    private CalendarEvent getMine(Long id) {
        CalendarEvent event = lambdaQuery()
                .eq(CalendarEvent::getId, id)
                .eq(CalendarEvent::getUserId, UserContext.getUserId())
                .one();
        if (event == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "日程不存在");
        }
        return event;
    }

    private void validateTime(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "结束时间必须晚于开始时间");
        }
    }

    private void validateStatus(String status) {
        if (!ACTIVE.equals(status) && !CANCELLED.equals(status)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "日程状态不合法");
        }
    }

    private CalendarEventVO toVO(CalendarEvent event) {
        return CalendarEventVO.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .startTime(event.getStartTime())
                .endTime(event.getEndTime())
                .location(event.getLocation())
                .remindTime(event.getRemindTime())
                .status(event.getStatus())
                .build();
    }
}
