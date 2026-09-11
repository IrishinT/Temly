package com.gitlab.tirishin.temly.models.dto.dashboard;

import com.gitlab.tirishin.temly.entities.PaletteColor;

/**
 * Отрезок времени конкретного проекта внутри дня.
 */
public record ProjectDurationDto(
        Long projectId,
        String projectName,
        Long clientId,
        String clientName,
        PaletteColor clientColor,
        long seconds
) {}