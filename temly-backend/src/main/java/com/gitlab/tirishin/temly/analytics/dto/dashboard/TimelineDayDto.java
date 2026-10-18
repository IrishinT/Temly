package com.gitlab.tirishin.temly.analytics.dto.dashboard;

import java.time.LocalDate;
import java.util.List;

/**
 * Столбец таймлайна за конкретную дату с разбивкой по проектам (Stacked Bar).
 */
public record TimelineDayDto(
        LocalDate date,
        long totalSeconds,
        List<ProjectDurationDto> projectBreakdown
) {}
