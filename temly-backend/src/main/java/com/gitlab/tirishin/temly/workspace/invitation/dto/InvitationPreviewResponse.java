package com.gitlab.tirishin.temly.workspace.invitation.dto;

public record InvitationPreviewResponse(
        String workspaceName,
        String inviterName,
        String emailMasked
) {}