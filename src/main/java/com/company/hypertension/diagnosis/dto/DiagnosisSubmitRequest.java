package com.company.hypertension.diagnosis.dto;

import java.util.Map;

public record DiagnosisSubmitRequest(
        String moduleCode,
        Map<String, Object> formData
) {
}
