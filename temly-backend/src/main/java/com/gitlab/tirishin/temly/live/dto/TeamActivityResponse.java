package com.gitlab.tirishin.temly.live.dto;

import com.gitlab.tirishin.temly.models.dto.dashboard.ProjectShareDto;

import java.util.List;

public record TeamActivityResponse(
        TeamActivitySummaryDto summary,
        List<HourlyPulseDto> hourlyPulse,
        List<ProjectShareDto> projectShare,
        List<TeamMemberStatusDto> members
) {}
