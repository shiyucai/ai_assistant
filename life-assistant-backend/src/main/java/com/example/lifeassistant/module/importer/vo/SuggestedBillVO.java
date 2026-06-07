package com.example.lifeassistant.module.importer.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SuggestedBillVO {

    private LocalDate billDate;
    private String category;
    private BigDecimal amount;
    private String type;
    private String merchant;
    private String paymentMethod;
    private String note;
}
