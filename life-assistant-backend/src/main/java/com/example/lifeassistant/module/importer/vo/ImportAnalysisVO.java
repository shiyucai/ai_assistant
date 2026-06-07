package com.example.lifeassistant.module.importer.vo;

import com.example.lifeassistant.module.bill.vo.BillVO;
import com.example.lifeassistant.module.calendar.vo.CalendarEventVO;
import com.example.lifeassistant.module.todo.vo.TodoVO;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ImportAnalysisVO {

    private String sourceName;
    private String modelName;
    private String summary;
    private Boolean autoApplied = false;
    private List<SuggestedTodoVO> todos = new ArrayList<>();
    private List<SuggestedCalendarVO> calendars = new ArrayList<>();
    private List<SuggestedBillVO> bills = new ArrayList<>();
    private List<String> warnings = new ArrayList<>();
    private List<TodoVO> createdTodos = new ArrayList<>();
    private List<CalendarEventVO> createdCalendars = new ArrayList<>();
    private List<BillVO> createdBills = new ArrayList<>();
}
