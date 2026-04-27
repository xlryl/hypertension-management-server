package com.company.hypertension.diagnosis.dto;

import java.util.Map;

public record DiagnosisSubmitRequest(
        String patientId,
        String moduleCode,
        Map<String, Object> formData
) {
}
