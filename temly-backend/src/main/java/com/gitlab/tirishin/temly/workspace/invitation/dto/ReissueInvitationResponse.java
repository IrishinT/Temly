package com.gitlab.tirishin.temly.workspace.invitation.dto;

import java.time.Instant;

public record ReissueInvitationResponse(
        String inviteUrl,
        Instant expiresAt
) {}