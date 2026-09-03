package com.gitlab.tirishin.temly.models.dto.dashboard;

import java.util.List;

/**
 * Линия тренда проекта по дням (Multi-line chart).
 */
public record ProjectTrendDto(
        Long projectId,
        String projectName,
        List<DailyProjectDurationDto> points
) {}
