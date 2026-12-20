package com.nqtmaster.module.admin.dto;

import com.nqtmaster.module.user.RoleName;

public record UpdateAdminUserRequest(
        Boolean enabled,
        RoleName role
) {
}
