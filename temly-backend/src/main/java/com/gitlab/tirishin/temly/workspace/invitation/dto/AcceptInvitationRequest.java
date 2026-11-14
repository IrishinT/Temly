package com.gitlab.tirishin.temly.workspace.invitation.dto;

import jakarta.validation.constraints.NotBlank;

public record AcceptInvitationRequest(
        @NotBlank(message = "Token cannot be blank")
        String token
) {}