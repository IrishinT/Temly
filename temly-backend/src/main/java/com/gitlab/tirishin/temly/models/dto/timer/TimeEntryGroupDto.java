package com.gitlab.tirishin.temly.models.dto.timer;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.tag.dto.TagResponse;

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