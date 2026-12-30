package com.gitlab.tirishin.temly.timer.dto;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.tag.dto.TagResponse;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;

import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public record TimeEntryResponse(
        Long id,
        String description,
        Instant startTime,
        Instant originalStartTime,
        Instant endTime,
        Long duration,
        Long projectId,
        String projectName,
        Boolean isProjectArchived,
        Long clientId,
        String clientName,
        PaletteColor clientColor,
        Long userId,
        String userEmail,
        String userName,
        // Последняя правка: null, если запись не правили. Фронт сравнивает updatedById с userId записи
        Instant updatedAt,
        Long updatedById,
        String updatedByName,
        List<TagResponse> tags
) {
    public static TimeEntryResponse fromEntity(TimeEntryEntity entity) {
        Long projectId = null;
        String projectName = null;
        Boolean isProjectArchived = false;
        Long clientId = null;
        String clientName = null;
        PaletteColor clientColor = null;

        if (entity.getProject() != null) {
            projectId = entity.getProject().getId();
            projectName = entity.getProject().getName();
            isProjectArchived = entity.getProject().isArchived();

            if (entity.getProject().getClient() != null) {
                clientId = entity.getProject().getClient().getId();
                clientName = entity.getProject().getClient().getName();
                clientColor = entity.getProject().getClient().getColor();
                isProjectArchived = isProjectArchived ? isProjectArchived : entity.getProject().getClient().isArchived();
            }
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
                entity.getOriginalStartTime(),
                entity.getEndTime(),
                entity.getDuration(),
                projectId,
                projectName,
                isProjectArchived,
                clientId,
                clientName,
                clientColor,
                entity.getUser().getId(),
                entity.getUser().getEmail(),
                entity.getUser().getFullName(),
                entity.getUpdatedAt(),
                entity.getUpdatedBy() != null ? entity.getUpdatedBy().getId() : null,
                entity.getUpdatedBy() != null ? entity.getUpdatedBy().getFullName() : null,
                tags
        );
    }
}
