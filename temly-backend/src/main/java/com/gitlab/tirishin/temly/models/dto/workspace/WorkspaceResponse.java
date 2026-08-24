package com.gitlab.tirishin.temly.models.dto.workspace;

import com.gitlab.tirishin.temly.entities.WorkspaceEntity;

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
                entity.getIsPersonal(),
                entity.getCreatedAt()
        );
    }
}