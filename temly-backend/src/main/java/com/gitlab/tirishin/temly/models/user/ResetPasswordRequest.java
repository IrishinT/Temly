package com.gitlab.tirishin.temly.models.user;

import com.gitlab.tirishin.temly.models.user.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "Token cannot be blank")
        String token,

        @NotBlank(message = "New password cannot be blank")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @ValidPassword
        String newPassword
) {}
