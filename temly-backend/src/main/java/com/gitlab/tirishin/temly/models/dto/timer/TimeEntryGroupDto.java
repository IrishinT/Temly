package com.gitlab.tirishin.temly.models.dto.timer;

import com.gitlab.tirishin.temly.entities.PaletteColor;
import com.gitlab.tirishin.temly.models.tags.TagResponse;

import java.util.List;

public record TimeEntryGroupDto(
        String groupKey,
        String description,
        Long projectId,
        String projectName,
        Boolean isProjectArchived,
        Long clientId,
        String clientName,
        PaletteColor clientColor,
        List<TagResponse> tags,
        long totalDurationSeconds,
        List<WeekTimeEntryItemDto> entries
) {}