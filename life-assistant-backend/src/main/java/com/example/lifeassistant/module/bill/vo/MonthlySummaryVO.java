package com.example.lifeassistant.module.bill.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MonthlySummaryVO {

    private String month;
    private BigDecimal totalExpense;
    private BigDecimal totalIncome;
    private BigDecimal balance;

    public void normalize() {
        if (totalExpense == null) {
            totalExpense = BigDecimal.ZERO;
        }
        if (totalIncome == null) {
            totalIncome = BigDecimal.ZERO;
        }
        balance = totalIncome.subtract(totalExpense);
    }
}
