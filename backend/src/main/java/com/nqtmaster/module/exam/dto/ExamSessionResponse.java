package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.coding.dto.CodingProblemResponse;
import com.nqtmaster.module.coding.dto.CodingSubmissionResponse;
import com.nqtmaster.module.exam.AttemptStatus;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.question.ExamSection;

import java.time.Instant;
import java.util.List;

public record ExamSessionResponse(
        Long attemptId,
        String examCode,
        String examTitle,
        ExamMode examMode,
        AttemptStatus status,
        boolean sectionNavigationLocked,
        Integer activeSectionOrder,
        Integer totalDurationMinutes,
        Instant startedAt,
        Instant expiresAt,
        Instant serverNow,
        Long remainingSeconds,
        int tabSwitchCount,
        int focusLossCount,
        List<SessionSectionDto> sections,
        List<SessionQuestionDto> questions,
        List<SavedResponseDto> savedResponses
) {
    public record SessionSectionDto(
            Long sectionId,
            ExamSection sectionType,
            String title,
            int sectionOrder,
            int durationMinutes
    ) {
    }

    public record SessionQuestionDto(
            Long examQuestionId,
            Long questionId,
            Integer sectionOrder,
            ExamSection sectionType,
            String topic,
            String subtopic,
            String difficulty,
            String questionType,
            String sourceLabel,
            Integer questionOrder,
            String questionText,
            Integer expectedTimeSeconds,
            java.math.BigDecimal marks,
            java.math.BigDecimal negativeMarks,
            List<ShuffledOptionDto> options,
            CodingProblemResponse codingProblem,
            CodingSubmissionResponse latestCodingSubmission
    ) {
    }

    public record SavedResponseDto(
            Long examQuestionId,
            Long selectedOptionId,
            boolean markedForReview,
            boolean visited,
            int timeSpentSeconds
    ) {
    }
}
