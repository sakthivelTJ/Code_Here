package com.nqtmaster.module.admin.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BatchQuestionIdsRequest(
        @NotEmpty(message = "At least one question ID is required")
        List<Long> questionIds
) {
}
