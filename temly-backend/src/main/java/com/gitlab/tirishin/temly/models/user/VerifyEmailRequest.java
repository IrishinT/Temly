package com.gitlab.tirishin.temly.models.user;

import jakarta.validation.constraints.NotBlank;

public record VerifyEmailRequest(
        @NotBlank(message = "Token cannot be blank")
        String token
) {}