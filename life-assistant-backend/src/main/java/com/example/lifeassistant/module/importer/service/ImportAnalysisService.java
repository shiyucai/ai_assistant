package com.example.lifeassistant.module.importer.service;

import com.example.lifeassistant.module.importer.dto.AnalyzeTextRequest;
import com.example.lifeassistant.module.importer.vo.ImportAnalysisVO;
import org.springframework.web.multipart.MultipartFile;

public interface ImportAnalysisService {

    ImportAnalysisVO analyzeText(AnalyzeTextRequest request);

    ImportAnalysisVO analyzeFile(MultipartFile file, String description, Boolean autoApply);
}
