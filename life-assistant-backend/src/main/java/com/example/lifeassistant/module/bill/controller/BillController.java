package com.example.lifeassistant.module.bill.controller;

import com.example.lifeassistant.common.Result;
import com.example.lifeassistant.module.bill.dto.BillCreateRequest;
import com.example.lifeassistant.module.bill.service.BillService;
import com.example.lifeassistant.module.bill.vo.BillVO;
import com.example.lifeassistant.module.bill.vo.CategorySummaryVO;
import com.example.lifeassistant.module.bill.vo.MonthlySummaryVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/bill")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    @PostMapping
    public Result<BillVO> create(@Valid @RequestBody BillCreateRequest request) {
        return Result.success(billService.create(request));
    }

    @GetMapping("/monthly-summary")
    public Result<MonthlySummaryVO> monthlySummary(@RequestParam String month) {
        return Result.success(billService.monthlySummary(YearMonth.parse(month)));
    }

    @GetMapping("/category-summary")
    public Result<List<CategorySummaryVO>> categorySummary(@RequestParam String month) {
        return Result.success(billService.categorySummary(YearMonth.parse(month)));
    }
}
