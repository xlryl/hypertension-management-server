package com.company.hypertension.diagnosis.controller;

import com.company.hypertension.common.ApiResponse;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitRequest;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitResponse;
import com.company.hypertension.diagnosis.service.DiagnosisService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/hypertension/diagnosis")
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    public DiagnosisController(DiagnosisService diagnosisService) {
        this.diagnosisService = diagnosisService;
    }

    @PostMapping("/submit")
    public ApiResponse<DiagnosisSubmitResponse> submit(@RequestBody DiagnosisSubmitRequest request) {
        return ApiResponse.success(diagnosisService.submit(request));
    }
}
