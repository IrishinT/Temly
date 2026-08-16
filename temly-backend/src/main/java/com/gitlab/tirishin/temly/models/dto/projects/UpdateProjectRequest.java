package com.gitlab.tirishin.temly.models.dto.projects;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(

        @NotBlank
        @Size(min = 1, max=100, message = "Project name length must be between 1 and 100 chars.")
        String name
) {

}
