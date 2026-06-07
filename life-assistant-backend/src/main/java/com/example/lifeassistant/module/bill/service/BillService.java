package com.example.lifeassistant.module.bill.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.lifeassistant.module.bill.dto.BillCreateRequest;
import com.example.lifeassistant.module.bill.entity.Bill;
import com.example.lifeassistant.module.bill.vo.BillVO;
import com.example.lifeassistant.module.bill.vo.CategorySummaryVO;
import com.example.lifeassistant.module.bill.vo.MonthlySummaryVO;

import java.time.YearMonth;
import java.util.List;

public interface BillService extends IService<Bill> {

    BillVO create(BillCreateRequest request);

    MonthlySummaryVO monthlySummary(YearMonth month);

    List<CategorySummaryVO> categorySummary(YearMonth month);
}
