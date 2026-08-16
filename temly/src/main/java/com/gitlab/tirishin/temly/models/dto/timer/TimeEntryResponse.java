package com.gitlab.tirishin.temly.models.dto.timer;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;

import java.time.Instant;

public record TimeEntryResponse(
        Long id,
        String description,
        Instant startTime,
        Instant endTime,
        Long duration,
        Long projectId,
        String projectName
) {

    public static TimeEntryResponse fromEntity(TimeEntryEntity entity) {
        Long projectId = null;
        String projectName = null;

        if (entity.getProject() != null) {
            projectId = entity.getProject().getId();
            projectName = entity.getProject().getName();
        }

        return new TimeEntryResponse(
                entity.getId(),
                entity.getDescription(),
                entity.getStartTime(),
                entity.getEndTime(),
                entity.getDuration(),
                projectId,
                projectName
        );
    }
}
