package com.example.lifeassistant.module.bill.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.lifeassistant.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bill")
public class Bill extends BaseEntity {

    private Long userId;
    private LocalDate billDate;
    private String category;
    private BigDecimal amount;
    private String type;
    private String merchant;
    private String paymentMethod;
    private String note;
}
