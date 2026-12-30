package com.gitlab.tirishin.temly.timer.dto;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.tag.dto.TagResponse;

import java.time.Instant;
import java.util.List;

public record WeekTimeEntryItemDto(
        Long id,
        String description,
        Long projectId,
        String projectName,
        Boolean isProjectArchived,
        Long clientId,
        String clientName,
        PaletteColor clientColor,
        List<TagResponse> tags,
        Instant startTime,
        Instant originalStartTime,
        Instant endTime,
        long durationSeconds,
        int daysOffset,
        boolean isRunning,
        Instant updatedAt,
        Long updatedById,
        String updatedByName
) {}
