package com.gitlab.tirishin.temly.analytics.dto.dashboard;

/**
 * Сводные KPI-показатели верхнего уровня за выбранный период.
 */
public record DashboardSummaryDto(
        long totalSeconds,
        long averageSecondsPerActiveDay
) {}
