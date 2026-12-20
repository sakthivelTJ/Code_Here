package com.nqtmaster.module.analytics.dto;

import java.util.List;

public record WeaknessReportResponse(
        List<WeaknessItem> detectedWeaknesses,
        List<RoadmapStep> prioritizedRoadmap
) {
    public record WeaknessItem(
            String caseCode,
            String severity,
            String title,
            String evidence,
            String recommendation,
            String suggestedExamCode,
            String suggestedTopic,
            String suggestedDifficulty
    ) {
    }

    public record RoadmapStep(
            int priority,
            String focusArea,
            String action,
            String targetMetric
    ) {
    }
}
