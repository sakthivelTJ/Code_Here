package com.nqtmaster.module.ai.dto;

import com.nqtmaster.module.ai.GenerationLogStatus;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.question.SourceType;

import java.time.Instant;
import java.util.List;

public record GenerationStatusResponse(
        boolean geminiEnabled,
        boolean geminiConfigured,
        String providerName,
        boolean backgroundGenerationEnabled,
        int minQuestionsThreshold,
        int dailyRequestLimit,
        int requestsUsedToday,
        long totalValidationsPassed,
        long totalValidationsRejected,
        List<LogDto> recentLogs
) {
    public record LogDto(
            Long id,
            String providerName,
            ExamSection section,
            String topic,
            DifficultyLevel difficulty,
            SourceType sourceType,
            int requestedCount,
            int generatedCount,
            int approvedCount,
            int rejectedCount,
            int apiCallsUsed,
            GenerationLogStatus status,
            String errorMessage,
            Instant createdAt
    ) {
    }
}
