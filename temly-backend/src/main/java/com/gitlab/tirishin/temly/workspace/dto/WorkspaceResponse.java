package com.gitlab.tirishin.temly.workspace.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;

import java.time.Instant;

public record WorkspaceResponse(
        Long id,
        String name,
        Boolean isPersonal,
        Instant createdAt
) {
    public static WorkspaceResponse fromEntity(WorkspaceEntity entity) {
        return new WorkspaceResponse(
                entity.getId(),
                entity.getName(),
                entity.isPersonal(),
                entity.getCreatedAt()
        );
    }
}