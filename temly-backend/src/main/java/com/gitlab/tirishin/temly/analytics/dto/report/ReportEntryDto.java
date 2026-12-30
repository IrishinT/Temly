package com.gitlab.tirishin.temly.analytics.dto.report;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.tag.dto.TagResponse;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;

import java.time.Instant;
import java.util.List;

/**
 * Запись для плоского списка отчёта, дополненная признаком ручного создания или изменения времени.
 */
public record ReportEntryDto(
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
        Instant updatedAt,
        Long updatedById,
        String updatedByName,
        List<TagResponse> tags,
        Boolean isManual
) {
    public static ReportEntryDto fromEntity(TimeEntryEntity entity) {
        TimeEntryResponse entry = TimeEntryResponse.fromEntity(entity);
        return new ReportEntryDto(
                entry.id(),
                entry.description(),
                entry.startTime(),
                entry.originalStartTime(),
                entry.endTime(),
                entry.duration(),
                entry.projectId(),
                entry.projectName(),
                entry.isProjectArchived(),
                entry.clientId(),
                entry.clientName(),
                entry.clientColor(),
                entry.userId(),
                entry.userEmail(),
                entry.userName(),
                entry.updatedAt(),
                entry.updatedById(),
                entry.updatedByName(),
                entry.tags(),
                entity.getIsManual()
        );
    }
}
