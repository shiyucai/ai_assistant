package com.example.lifeassistant.module.importer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AnalyzeTextRequest {

    @NotBlank
    @Size(max = 20000)
    private String content;

    @Size(max = 255)
    private String sourceName;

    private Boolean autoApply = true;
}
