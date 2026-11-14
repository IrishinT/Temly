package com.gitlab.tirishin.temly.workspace.invitation.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceInvitationEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;

import java.time.Instant;

public record WorkspaceInvitationResponse(
        Long id,
        String email,
        WorkspaceRole role,
        Long invitedByUserId,
        String invitedByUserName,
        Instant createdAt,
        Instant expiresAt
) {
    public static WorkspaceInvitationResponse fromEntity(WorkspaceInvitationEntity entity) {
        return new WorkspaceInvitationResponse(
                entity.getId(),
                entity.getEmail(),
                entity.getRole(),
                entity.getInvitedBy().getId(),
                entity.getInvitedBy().getFullName(),
                entity.getCreatedAt(),
                entity.getExpiresAt()
        );
    }
}