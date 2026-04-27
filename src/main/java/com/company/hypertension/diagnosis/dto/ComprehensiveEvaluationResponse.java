package com.company.hypertension.diagnosis.dto;

import java.util.List;

public record ComprehensiveEvaluationResponse(
        String summaryLevel,
        String summaryDesc,
        List<ConclusionItem> conclusionList,
        List<String> manageTags,
        List<String> adviceList,
        List<FollowupItem> followupList
) {
    public record ConclusionItem(String label, String value) {
    }

    public record FollowupItem(String label, String value) {
    }
}
