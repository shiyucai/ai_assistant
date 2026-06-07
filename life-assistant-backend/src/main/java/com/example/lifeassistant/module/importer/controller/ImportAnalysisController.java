package com.example.lifeassistant.module.importer.controller;

import com.example.lifeassistant.common.Result;
import com.example.lifeassistant.module.importer.dto.AnalyzeTextRequest;
import com.example.lifeassistant.module.importer.service.ImportAnalysisService;
import com.example.lifeassistant.module.importer.vo.ImportAnalysisVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
public class ImportAnalysisController {

    private final ImportAnalysisService importAnalysisService;

    @PostMapping("/analyze-text")
    public Result<ImportAnalysisVO> analyzeText(@Valid @RequestBody AnalyzeTextRequest request) {
        return Result.success(importAnalysisService.analyzeText(request));
    }

    @PostMapping("/analyze-file")
    public Result<ImportAnalysisVO> analyzeFile(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "true") Boolean autoApply
    ) {
        return Result.success(importAnalysisService.analyzeFile(file, description, autoApply));
    }
}
