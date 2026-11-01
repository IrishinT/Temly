package com.gitlab.tirishin.temly.analytics.dto.dashboard;

import com.gitlab.tirishin.temly.common.PaletteColor;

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