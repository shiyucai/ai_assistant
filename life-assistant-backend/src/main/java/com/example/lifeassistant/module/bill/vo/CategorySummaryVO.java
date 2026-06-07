package com.example.lifeassistant.module.bill.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CategorySummaryVO {

    private String category;
    private BigDecimal totalAmount;
}
