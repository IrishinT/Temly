package com.gitlab.tirishin.temly.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthenticateUserRequest(
        @NotBlank(message = "Email cannot be blank")
        @Size(max = 254, message = "Email cannot exceed 254 characters")
        @Email(message = "Email must be a valid email address")
        String email,

        @NotBlank(message = "Password cannot be blank")
        @Size(max = 128, message = "Password cannot exceed 128 characters")
        String password
) {
}
