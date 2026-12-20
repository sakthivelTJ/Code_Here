package com.nqtmaster.module.question.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionOptionRequest(
        @NotBlank(message = "Option text is required")
        @Size(max = 1000, message = "Option text must be at most 1000 characters")
        String optionText,

        boolean correct
) {
}
