package com.gitlab.tirishin.temly.workspace.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AddMemberRequest(
        @NotBlank(message = "Email cannot be blank")
        @Email(message = "Email must be a valid email address")
        String email,

        @NotNull(message = "Role is required")
        WorkspaceRole role
) {
}