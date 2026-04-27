package com.company.hypertension.diagnosis.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record DiagnosisRecordResponse(
        Long id,
        String patientId,
        String moduleCode,
        Map<String, Object> formData,
        DiagnosisSubmitResponse result,
        LocalDateTime submittedAt
) {
}
