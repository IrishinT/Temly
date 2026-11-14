package com.gitlab.tirishin.temly.workspace.invitation.dto;

import java.time.Instant;

public record CreateInvitationResponse(
        Long id,
        String email,
        String inviteUrl,
        Instant expiresAt
) {}