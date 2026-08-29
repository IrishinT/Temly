package com.gitlab.tirishin.temly.models.dto.member;

import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(
        @NotNull(message = "Role is required")
        WorkspaceRole role
) {
}