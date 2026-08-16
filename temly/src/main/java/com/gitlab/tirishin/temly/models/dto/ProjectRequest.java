package com.gitlab.tirishin.temly.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectRequest(

        @NotBlank
        @Size(min = 1, max=100, message = "Project name length must be between 1 and 100 chars.")
        String name
) {

}
