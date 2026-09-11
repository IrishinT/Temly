package com.gitlab.tirishin.temly.models.dto.dashboard;

import com.gitlab.tirishin.temly.entities.PaletteColor;

import java.util.List;

public record ClientShareDto(
        Long clientId,
        String clientName,
        PaletteColor color,
        long totalSeconds,
        double percentage,
        List<ProjectShareDto> projects
) {}