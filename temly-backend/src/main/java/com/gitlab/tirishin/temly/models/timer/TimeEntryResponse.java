package com.gitlab.tirishin.temly.models.timer;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.models.tags.TagResponse;

import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public record TimeEntryResponse(
        Long id,
        String description,
        Instant startTime,
        Instant endTime,
        Long duration,
        Long projectId,
        String projectName,
        List<TagResponse> tags
) {

    public static TimeEntryResponse fromEntity(TimeEntryEntity entity) {
        Long projectId = null;
        String projectName = null;

        if (entity.getProject() != null) {
            projectId = entity.getProject().getId();
            projectName = entity.getProject().getName();
        }

        List<TagResponse> tags = Collections.emptyList();
        if (entity.getTags() != null && !entity.getTags().isEmpty()) {
            tags = entity.getTags().stream()
                    .map(TagResponse::fromEntity)
                    .sorted(Comparator.comparing(TagResponse::name))
                    .toList();
        }

        return new TimeEntryResponse(
                entity.getId(),
                entity.getDescription(),
                entity.getStartTime(),
                entity.getEndTime(),
                entity.getDuration(),
                projectId,
                projectName,
                tags
        );
    }
}