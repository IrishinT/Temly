package com.gitlab.tirishin.temly.models.dto.timer;

import com.gitlab.tirishin.temly.entities.PaletteColor;
import com.gitlab.tirishin.temly.models.tags.TagResponse;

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
        Instant endTime,
        long durationSeconds,
        int daysOffset,
        boolean isRunning
) {}