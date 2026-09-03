package com.gitlab.tirishin.temly.models.dto.dashboard;

/**
 * Отрезок времени конкретного проекта внутри дня.
 */
public record ProjectDurationDto(
        Long projectId,
        String projectName,
        long seconds
) {}
