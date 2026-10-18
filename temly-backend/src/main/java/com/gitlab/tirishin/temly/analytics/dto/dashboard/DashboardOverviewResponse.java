package com.gitlab.tirishin.temly.analytics.dto.dashboard;

import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;

import java.util.List;

/**
 * Единый корневой ответ Дашборда со всеми визуализациями и сводками за период.
 */
public record DashboardOverviewResponse(
        DashboardSummaryDto summary,
        List<ClientShareDto> clientShares,
        List<TimelineDayDto> projectTimeline,
        List<HourlyAveragePulseDto> averagePulse,
        List<TimeEntryResponse> timeEntries
) {}