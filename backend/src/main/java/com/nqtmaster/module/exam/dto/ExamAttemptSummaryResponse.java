package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.exam.AttemptStatus;
import com.nqtmaster.module.exam.DifficultyFilterMode;
import com.nqtmaster.module.exam.ExamAttempt;
import com.nqtmaster.module.exam.ExamMode;

import java.math.BigDecimal;
import java.time.Instant;

public record ExamAttemptSummaryResponse(
        Long attemptId,
        String examCode,
        String examTitle,
        ExamMode examMode,
        DifficultyFilterMode difficultyMode,
        int easyPct,
        int mediumPct,
        int hardPct,
        int expertPct,
        Long randomSeed,
        AttemptStatus status,
        int totalQuestions,
        BigDecimal totalMarks,
        BigDecimal score,
        BigDecimal accuracyPct,
        Instant createdAt
) {
    public static ExamAttemptSummaryResponse from(ExamAttempt a) {
        return new ExamAttemptSummaryResponse(
                a.getId(),
                a.getExam().getCode(),
                a.getExam().getTitle(),
                a.getExamMode(),
                a.getDifficultyMode(),
                a.getEasyPct(),
                a.getMediumPct(),
                a.getHardPct(),
                a.getExpertPct(),
                a.getRandomSeed(),
                a.getStatus(),
                a.getTotalQuestions(),
                a.getTotalMarks(),
                a.getScore(),
                a.getAccuracyPct(),
                a.getCreatedAt()
        );
    }
}
