package com.gitlab.tirishin.temly.models.user;

import com.gitlab.tirishin.temly.models.user.validation.PersonName;
import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequest(
        @NotBlank(message = "First name cannot be blank")
        @PersonName
        String firstName,

        @NotBlank(message = "Last name cannot be blank")
        @PersonName
        String lastName
) {}
