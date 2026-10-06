package com.gitlab.tirishin.temly.models.dashboard;

import com.gitlab.tirishin.temly.models.dto.dashboard.*;
import com.gitlab.tirishin.temly.models.dto.dashboard.ProjectShareDto;
import com.gitlab.tirishin.temly.models.timer.TimeEntryResponse;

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