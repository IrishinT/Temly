package com.gitlab.tirishin.temly.models.dto.workspace;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWorkspaceRequest(
        @NotBlank(message = "Workspace name cannot be blank")
        @Size(min = 1, max = 100, message = "Workspace name must be between 1 and 100 characters")
        String name
) {
}
