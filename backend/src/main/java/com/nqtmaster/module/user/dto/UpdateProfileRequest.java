package com.nqtmaster.module.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @Size(max = 100, message = "Target role must be at most 100 characters")
        String targetRole,

        @Size(max = 160, message = "College name must be at most 160 characters")
        String college,

        @Min(value = 2000, message = "Graduation year must be >= 2000")
        @Max(value = 2035, message = "Graduation year must be <= 2035")
        Integer graduationYear,

        @Size(max = 30, message = "Preferred language must be at most 30 characters")
        String preferredLanguage
) {
}
