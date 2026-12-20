package com.nqtmaster.module.question.dto;

import com.nqtmaster.module.question.QuestionStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
        @NotNull(message = "Status is required")
        QuestionStatus status
) {
}
