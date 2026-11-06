package com.gitlab.tirishin.temly.auth.dto;

import com.gitlab.tirishin.temly.user.validation.PasswordComplexity;
import com.gitlab.tirishin.temly.user.validation.PersonName;
import com.gitlab.tirishin.temly.user.validation.StrictEmail;
import com.gitlab.tirishin.temly.user.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "First name cannot be blank")
        @PersonName
        String firstName,

        @NotBlank(message = "Last name cannot be blank")
        @PersonName
        String lastName,

        @NotBlank(message = "Email cannot be blank")
        @StrictEmail
        String email,

        @NotBlank(message = "Password cannot be blank")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @ValidPassword
        @PasswordComplexity
        String password
) {}
