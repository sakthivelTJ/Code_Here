package com.nqtmaster.module.analytics.dto;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;

import java.math.BigDecimal;
import java.util.List;

public record RecommendationsResponse(
        List<AdaptiveProfileDto> adaptiveProfiles,
        List<WeaknessReportResponse.WeaknessItem> topActions,
        String nextMockSummary
) {
    public record AdaptiveProfileDto(
            ExamSection section,
            boolean adaptiveEnabled,
            DifficultyLevel currentDifficulty,
            BigDecimal lastAccuracyPct,
            int avgSolvingSeconds,
            int consecutiveHighAccuracy,
            int consecutiveLowAccuracy,
            String recommendationNote
    ) {
    }
}
