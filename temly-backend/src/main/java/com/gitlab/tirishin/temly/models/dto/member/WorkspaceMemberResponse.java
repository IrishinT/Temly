package com.gitlab.tirishin.temly.models.dto.member;

import com.gitlab.tirishin.temly.entities.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;

import java.time.Instant;

public record WorkspaceMemberResponse(
        Long userId,
        String email,
        WorkspaceRole role,
        Instant joinedAt
) {
    public static WorkspaceMemberResponse fromEntity(WorkspaceMemberEntity entity) {
        return new WorkspaceMemberResponse(
                entity.getUser().getId(),
                entity.getUser().getEmail(),
                entity.getRole(),
                entity.getJoinedAt()
        );
    }
}