package com.example.lifeassistant.module.bill.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.lifeassistant.auth.UserContext;
import com.example.lifeassistant.common.BusinessException;
import com.example.lifeassistant.common.ErrorCode;
import com.example.lifeassistant.module.bill.dto.BillCreateRequest;
import com.example.lifeassistant.module.bill.entity.Bill;
import com.example.lifeassistant.module.bill.mapper.BillMapper;
import com.example.lifeassistant.module.bill.service.BillService;
import com.example.lifeassistant.module.bill.vo.BillVO;
import com.example.lifeassistant.module.bill.vo.CategorySummaryVO;
import com.example.lifeassistant.module.bill.vo.MonthlySummaryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class BillServiceImpl extends ServiceImpl<BillMapper, Bill> implements BillService {

    private static final String EXPENSE = "EXPENSE";
    private static final String INCOME = "INCOME";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillVO create(BillCreateRequest request) {
        validateType(request.getType());
        Bill bill = new Bill();
        bill.setUserId(UserContext.getUserId());
        bill.setBillDate(request.getBillDate());
        bill.setCategory(request.getCategory());
        bill.setAmount(request.getAmount());
        bill.setType(request.getType());
        bill.setMerchant(request.getMerchant());
        bill.setPaymentMethod(request.getPaymentMethod());
        bill.setNote(request.getNote());
        save(bill);
        return toVO(bill);
    }

    @Override
    public MonthlySummaryVO monthlySummary(YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(1).atDay(1);
        MonthlySummaryVO summary = baseMapper.selectMonthlySummary(UserContext.getUserId(), start, end);
        if (summary == null) {
            summary = new MonthlySummaryVO();
        }
        summary.setMonth(month.toString());
        summary.normalize();
        return summary;
    }

    @Override
    public List<CategorySummaryVO> categorySummary(YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(1).atDay(1);
        return baseMapper.selectCategorySummary(UserContext.getUserId(), start, end);
    }

    private void validateType(String type) {
        if (!EXPENSE.equals(type) && !INCOME.equals(type)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "账单类型只能是 EXPENSE 或 INCOME");
        }
    }

    private BillVO toVO(Bill bill) {
        return BillVO.builder()
                .id(bill.getId())
                .billDate(bill.getBillDate())
                .category(bill.getCategory())
                .amount(bill.getAmount())
                .type(bill.getType())
                .merchant(bill.getMerchant())
                .paymentMethod(bill.getPaymentMethod())
                .note(bill.getNote())
                .build();
    }
}
