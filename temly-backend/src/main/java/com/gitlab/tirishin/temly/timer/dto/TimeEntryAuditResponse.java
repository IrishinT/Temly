package com.gitlab.tirishin.temly.timer.dto;

import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditAction;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditLogEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryChanges;

import java.time.Instant;

public record TimeEntryAuditResponse(
        Long id,
        Long timeEntryId,
        Long actorUserId,
        String actorName,
        TimeEntryAuditAction action,
        Instant changedAt,
        TimeEntryChanges changes
) {
    public static TimeEntryAuditResponse fromEntity(TimeEntryAuditLogEntity entity) {
        return new TimeEntryAuditResponse(
                entity.getId(),
                entity.getTimeEntryId(),
                entity.getActor().getId(),
                entity.getActor().getFullName(),
                entity.getAction(),
                entity.getChangedAt(),
                entity.getChanges()
        );
    }
}
