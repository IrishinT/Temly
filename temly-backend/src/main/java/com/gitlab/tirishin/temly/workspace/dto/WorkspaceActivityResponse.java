package com.gitlab.tirishin.temly.workspace.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;

import java.time.Instant;
import java.util.Map;

public record WorkspaceActivityResponse(
        Long id,
        Long actorUserId,
        String actorName,
        WorkspaceActivityEventType eventType,
        WorkspaceActivitySubjectType subjectType,
        Long subjectId,
        Map<String, Object> details,
        Instant occurredAt
) {
    public static WorkspaceActivityResponse fromEntity(WorkspaceActivityLogEntity entity) {
        return new WorkspaceActivityResponse(
                entity.getId(),
                entity.getActor() != null ? entity.getActor().getId() : null,
                entity.getActor() != null ? entity.getActor().getFullName() : null,
                entity.getEventType(),
                entity.getSubjectType(),
                entity.getSubjectId(),
                entity.getDetails(),
                entity.getOccurredAt()
        );
    }
}
