package com.nqtmaster.module.exam.dto;

import java.time.Instant;

public record SaveResponseResult(
        Long examQuestionId,
        Long selectedOptionId,
        boolean markedForReview,
        boolean visited,
        int timeSpentSeconds,
        Instant savedAt,
        boolean timedOut,
        PracticeFeedback practiceFeedback
) {
    public record PracticeFeedback(
            boolean correct,
            Long correctOptionId,
            String explanation,
            String solutionSteps,
            String formulaHint
    ) {
    }
}
