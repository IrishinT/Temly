package com.gitlab.tirishin.temly.models.dto.dashboard;

/**
 * Сводные KPI-показатели верхнего уровня за выбранный период.
 */
public record DashboardSummaryDto(
        long totalSeconds,
        long totalEntriesCount,
        long averageSecondsPerActiveDay,
        int activeMembersCount,
        int totalMembersCount
) {}
