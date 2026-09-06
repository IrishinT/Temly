package com.gitlab.tirishin.temly.models.projects;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(
        @NotBlank(message = "Project name cannot be blank")
        @Size(min = 1, max = 100, message = "Project name length must be between 1 and 100 chars.")
        String name,

        @NotNull(message = "Client ID is required. Project must belong to a client.")
        Long clientId
) {}