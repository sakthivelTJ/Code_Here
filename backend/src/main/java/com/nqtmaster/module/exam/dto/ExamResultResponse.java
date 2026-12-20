package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.exam.AttemptStatus;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.exam.ProctorEventType;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ExamResultResponse(
        Long attemptId,
        String examCode,
        String examTitle,
        ExamMode examMode,
        AttemptStatus status,
        Long randomSeed,
        Instant startedAt,
        Instant submittedAt,
        long durationUsedSeconds,
        int totalQuestions,
        int attemptedCount,
        int correctCount,
        int wrongCount,
        int skippedCount,
        BigDecimal totalMarks,
        BigDecimal score,
        BigDecimal accuracyPct,
        int tabSwitchCount,
        int focusLossCount,
        List<BreakdownItem> sectionBreakdown,
        List<BreakdownItem> topicBreakdown,
        List<BreakdownItem> difficultyBreakdown,
        List<ProctorEventDto> proctorEvents,
        List<QuestionReviewDto> questionReviews
) {
    public record BreakdownItem(
            String name,
            int total,
            int correct,
            int wrong,
            int skipped,
            BigDecimal score,
            BigDecimal maxScore,
            BigDecimal accuracyPct
    ) {
    }

    public record ProctorEventDto(
            ProctorEventType eventType,
            String details,
            Instant occurredAt
    ) {
    }

    public record QuestionReviewDto(
            Long examQuestionId,
            Long questionId,
            Integer questionOrder,
            ExamSection sectionType,
            String topic,
            DifficultyLevel difficulty,
            String sourceLabel,
            String questionText,
            List<ShuffledOptionDto> options,
            Long selectedOptionId,
            Long correctOptionId,
            boolean correct,
            boolean skipped,
            BigDecimal marksAwarded,
            BigDecimal maxMarks,
            int timeSpentSeconds,
            String explanation,
            String solutionSteps,
            String formulaHint
    ) {
    }
}
