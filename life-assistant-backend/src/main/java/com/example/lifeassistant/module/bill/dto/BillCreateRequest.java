package com.example.lifeassistant.module.bill.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class BillCreateRequest {

    @NotNull
    private LocalDate billDate;

    @NotBlank
    @Size(max = 32)
    private String category;

    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal amount;

    @NotBlank
    private String type;

    @Size(max = 64)
    private String merchant;

    @Size(max = 32)
    private String paymentMethod;

    @Size(max = 500)
    private String note;
}
