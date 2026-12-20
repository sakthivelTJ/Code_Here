package com.nqtmaster.module.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SystemSettingsDto(
        @NotNull @Min(1) @Max(500)
        Integer minQuestionsPerSectionDifficulty,

        @NotNull @Min(0) @Max(10000)
        Integer dailyGeminiRequestLimit,

        @NotNull
        Boolean backgroundGenerationEnabled,

        Integer geminiRequestsToday,
        boolean geminiConfigured,
        boolean judge0Configured
) {
}
