package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.exam.ProctorEventType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProctorEventRequest(
        @NotNull(message = "eventType is required")
        ProctorEventType eventType,

        @Size(max = 255)
        String details
) {
}
