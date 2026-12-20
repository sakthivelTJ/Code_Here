package com.nqtmaster.module.analytics.dto;

import com.nqtmaster.module.analytics.MasteryLevel;
import com.nqtmaster.module.question.ExamSection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AnalyticsDashboardResponse(
        int totalMockAttempts,
        BigDecimal highestScorePct,
        BigDecimal averageScorePct,
        BigDecimal overallAccuracyPct,
        long totalQuestionsAttempted,
        long totalQuestionsSkipped,
        BigDecimal averageSolvingTimeSeconds,
        BigDecimal codingSuccessRatePct,
        int codingSubmissionsCount,
        int codingAcceptedCount,
        List<TrendPoint> performanceTrend,
        List<SectionMetric> sectionPerformance,
        List<DifficultyMetric> difficultyPerformance,
        List<TopicMasteryItem> topicMastery,
        List<TopicMasteryItem> strongTopics,
        List<TopicMasteryItem> weakTopics,
        String recommendedNextMockCode,
        String recommendedNextMockReason,
        String disclaimer
) {
    public record TrendPoint(
            Long attemptId,
            String label,
            String examTitle,
            BigDecimal scorePct,
            BigDecimal accuracyPct,
            BigDecimal avgTimeSeconds,
            Instant date
    ) {
    }

    public record SectionMetric(
            String section,
            int attempts,
            BigDecimal accuracyPct,
            BigDecimal avgTimeSeconds
    ) {
    }

    public record DifficultyMetric(
            String difficulty,
            int total,
            int correct,
            BigDecimal accuracyPct
    ) {
    }

    public record TopicMasteryItem(
            ExamSection section,
            String topic,
            int attemptsCount,
            int correctCount,
            BigDecimal accuracyPct,
            BigDecimal avgTimeSeconds,
            MasteryLevel masteryLevel
    ) {
    }
}
