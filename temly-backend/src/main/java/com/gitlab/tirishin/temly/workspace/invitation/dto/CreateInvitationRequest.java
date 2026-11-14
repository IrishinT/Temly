package com.gitlab.tirishin.temly.workspace.invitation.dto;

import com.gitlab.tirishin.temly.user.validation.StrictEmail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateInvitationRequest(
        @NotBlank(message = "Email cannot be blank")
        @Size(max = 254, message = "Email cannot exceed 254 characters")
        @StrictEmail
        String email
) {}