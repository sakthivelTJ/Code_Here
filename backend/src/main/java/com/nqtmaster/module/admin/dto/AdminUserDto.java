package com.nqtmaster.module.admin.dto;

import com.nqtmaster.module.user.RoleName;

import java.time.Instant;

public record AdminUserDto(
        Long id,
        String fullName,
        String email,
        RoleName role,
        boolean enabled,
        Instant createdAt
) {
}
