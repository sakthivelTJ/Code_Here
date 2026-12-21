package com.nqtmaster.module.coding.dto;

import com.nqtmaster.module.question.DifficultyLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GenerateCodingProblemRequest(
        @NotBlank(message = "DSA topic is required.")
        @Size(max = 100, message = "Topic name must be at most 100 characters.")
        String topic,

        @NotNull(message = "Difficulty level is required.")
        DifficultyLevel difficulty
) {
}
