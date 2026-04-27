package com.company.hypertension.diagnosis.dto;

import java.util.List;

public record DiagnosisSubmitResponse(
        String diagnosisTitle,
        String diagnosisSubtitle,
        String riskLevel,
        String riskDescription,
        List<TodItem> todItems,
        List<List<String>> targets,
        List<String> exams,
        List<DrugRecommendation> drugs,
        List<String> followup,
        List<String> referral,
        List<String> references,
        String bpGradeText,
        Integer riskFactorCount,
        List<TagItem> riskFactorTags,
        List<TagItem> complicationTags,
        List<String> logicList,
        List<List<String>> managementAdvice,
        String patientSummary,
        String officeBpText,
        String targetValueText,
        List<TagItem> diseaseTags,
        List<String> planList,
        List<String> warningList,
        List<String> noteList
) {
    public record TodItem(String organ, String label, String status, String text) {
    }

    public record DrugRecommendation(String cls, String ex, String ind, String ref) {
    }

    public record TagItem(String text, String type) {
    }
}
