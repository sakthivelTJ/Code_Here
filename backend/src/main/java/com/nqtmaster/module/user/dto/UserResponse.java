package com.nqtmaster.module.user.dto;

import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserProfile;

import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String role,
        String targetRole,
        String college,
        Integer graduationYear,
        String preferredLanguage,
        Instant createdAt
) {
    public static UserResponse from(User user, UserProfile profile) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getName().name(),
                profile != null ? profile.getTargetRole() : "TCS NQT Candidate",
                profile != null ? profile.getCollege() : null,
                profile != null ? profile.getGraduationYear() : null,
                profile != null ? profile.getPreferredLanguage() : "JAVA_21",
                user.getCreatedAt()
        );
    }
}
