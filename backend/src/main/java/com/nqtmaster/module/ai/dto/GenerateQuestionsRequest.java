package com.nqtmaster.module.ai.dto;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.question.SourceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record GenerateQuestionsRequest(
        @NotNull(message = "Section is required")
        ExamSection section,

        @NotBlank(message = "Topic is required")
        String topic,

        @NotNull(message = "Difficulty is required")
        DifficultyLevel difficulty,

        @Min(1) @Max(10)
        Integer count,

        SourceType sourceType,

        Boolean autoApproveValidated
) {
}
