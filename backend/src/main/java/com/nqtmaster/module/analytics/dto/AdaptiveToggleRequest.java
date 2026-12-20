package com.nqtmaster.module.analytics.dto;

import com.nqtmaster.module.question.ExamSection;
import jakarta.validation.constraints.NotNull;

public record AdaptiveToggleRequest(
        ExamSection section,
        @NotNull Boolean enabled
) {
}
