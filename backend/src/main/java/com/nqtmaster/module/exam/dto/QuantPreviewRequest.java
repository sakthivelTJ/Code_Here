package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import jakarta.validation.constraints.NotNull;

public record QuantPreviewRequest(
        @NotNull ExamSection section,
        @NotNull DifficultyLevel difficulty,
        String topic,
        Long seed
) {
}
