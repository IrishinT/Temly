package com.gitlab.tirishin.temly.models.member;

import com.gitlab.tirishin.temly.entities.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;

import java.time.Instant;

public record WorkspaceMemberResponse(
        Long userId,
        String email,
        String userName,
        WorkspaceRole role,
        Instant joinedAt
) {
    public static WorkspaceMemberResponse fromEntity(WorkspaceMemberEntity entity) {
        return new WorkspaceMemberResponse(
                entity.getUser().getId(),
                entity.getUser().getEmail(),
                entity.getUser().getFullName(),
                entity.getRole(),
                entity.getJoinedAt()
        );
    }
}