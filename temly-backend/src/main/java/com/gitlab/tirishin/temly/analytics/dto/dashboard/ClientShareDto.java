package com.gitlab.tirishin.temly.analytics.dto.dashboard;

import com.gitlab.tirishin.temly.common.PaletteColor;

import java.util.List;

public record ClientShareDto(
        Long clientId,
        String clientName,
        PaletteColor color,
        long totalSeconds,
        double percentage,
        List<ProjectShareDto> projects
) {}