package com.nqtmaster.module.question.dto;

import com.nqtmaster.module.question.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record QuestionResponse(
        Long id,
        ExamSection section,
        Long categoryId,
        String topic,
        String subtopic,
        DifficultyLevel difficulty,
        QuestionType questionType,
        SourceType sourceType,
        String sourceLabel,
        QuestionStatus status,
        String questionText,
        String explanation,
        String solutionSteps,
        String formulaHint,
        Integer expectedTimeSeconds,
        BigDecimal marks,
        BigDecimal negativeMarks,
        Long usageCount,
        Long attemptCount,
        Long correctCount,
        BigDecimal qualityScore,
        List<QuestionOptionResponse> options,
        Instant createdAt,
        Instant updatedAt
) {
    public static QuestionResponse from(Question q, boolean includeAnswer) {
        List<QuestionOptionResponse> optDtos = q.getOptions().stream()
                .map(opt -> QuestionOptionResponse.from(opt, includeAnswer))
                .toList();

        return new QuestionResponse(
                q.getId(),
                q.getSection(),
                q.getCategory().getId(),
                q.getCategory().getTopic(),
                q.getCategory().getSubtopic(),
                q.getDifficulty(),
                q.getQuestionType(),
                q.getSource().getSourceType(),
                q.getSource().getLabel(),
                q.getStatus(),
                q.getQuestionText(),
                includeAnswer ? q.getExplanation() : null,
                includeAnswer ? q.getSolutionSteps() : null,
                includeAnswer ? q.getFormulaHint() : null,
                q.getExpectedTimeSeconds(),
                q.getMarks(),
                q.getNegativeMarks(),
                q.getUsageCount(),
                q.getAttemptCount(),
                q.getCorrectCount(),
                q.getQualityScore(),
                optDtos,
                q.getCreatedAt(),
                q.getUpdatedAt()
        );
    }
}
