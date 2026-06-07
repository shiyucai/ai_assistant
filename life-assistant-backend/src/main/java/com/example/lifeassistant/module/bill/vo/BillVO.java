package com.example.lifeassistant.module.bill.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class BillVO {

    private Long id;
    private LocalDate billDate;
    private String category;
    private BigDecimal amount;
    private String type;
    private String merchant;
    private String paymentMethod;
    private String note;
}
