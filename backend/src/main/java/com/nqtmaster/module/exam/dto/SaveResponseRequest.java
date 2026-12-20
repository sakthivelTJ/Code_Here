package com.nqtmaster.module.exam.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SaveResponseRequest(
        @NotNull(message = "examQuestionId is required")
        Long examQuestionId,

        Long selectedOptionId,

        Boolean markedForReview,

        Boolean visited,

        @Min(0)
        Integer timeSpentSeconds,

        Boolean checkAnswer
) {
}
