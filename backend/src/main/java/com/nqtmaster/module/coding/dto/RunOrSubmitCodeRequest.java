package com.nqtmaster.module.coding.dto;

import com.nqtmaster.module.coding.CodingLanguage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RunOrSubmitCodeRequest(
        @NotNull(message = "problemId is required")
        Long problemId,

        Long attemptId,

        @NotNull(message = "language is required")
        CodingLanguage language,

        @NotBlank(message = "Source code cannot be empty")
        @Size(max = 100000, message = "Source code exceeds maximum allowed length")
        String sourceCode
) {
}
