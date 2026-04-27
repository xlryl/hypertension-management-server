package com.company.hypertension.diagnosis.controller;

import com.company.hypertension.common.ApiResponse;
import com.company.hypertension.diagnosis.dto.ComprehensiveEvaluationResponse;
import com.company.hypertension.diagnosis.dto.DiagnosisRecordResponse;
import com.company.hypertension.diagnosis.service.DiagnosisRecordService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/hypertension/record")
public class DiagnosisRecordController {

    private final DiagnosisRecordService diagnosisRecordService;

    public DiagnosisRecordController(DiagnosisRecordService diagnosisRecordService) {
        this.diagnosisRecordService = diagnosisRecordService;
    }

    @GetMapping("/{patientId}")
    public ApiResponse<DiagnosisRecordResponse> getLatestRecord(@PathVariable String patientId,
                                                               @RequestParam("module") String moduleCode) {
        return ApiResponse.success(diagnosisRecordService.getLatestRecord(patientId, moduleCode));
    }

    @GetMapping("/{patientId}/history")
    public ApiResponse<List<DiagnosisRecordResponse>> getHistory(@PathVariable String patientId,
                                                                 @RequestParam(value = "module", required = false) String moduleCode) {
        return ApiResponse.success(diagnosisRecordService.getHistory(patientId, moduleCode));
    }

    @GetMapping("/{patientId}/comprehensive")
    public ApiResponse<ComprehensiveEvaluationResponse> getComprehensiveEvaluation(@PathVariable String patientId) {
        return ApiResponse.success(diagnosisRecordService.buildComprehensiveEvaluation(patientId));
    }
}
