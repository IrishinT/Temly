package com.gitlab.tirishin.temly.models.dashboard;

import com.gitlab.tirishin.temly.models.dto.dashboard.*;
import com.gitlab.tirishin.temly.models.dto.teamactivity.ProjectShareDto;

import java.util.List;

/**
 * Единый корневой ответ Дашборда со всеми визуализациями и сводками за период.
 */
public record DashboardOverviewResponse(
        DashboardSummaryDto summary,
        List<TimelineDayDto> timeline,
        List<CumulativePointDto> cumulative,
        List<ProjectTrendDto> projectTrends,
        List<ProjectShareDto> projectShares,
        List<HeatmapCellDto> heatmap,
        List<WorkScheduleDayDto> workSchedule,
        List<TopTimeEaterDto> topTimeEaters,
        List<MemberWorkloadDto> teamWorkload
) {}
