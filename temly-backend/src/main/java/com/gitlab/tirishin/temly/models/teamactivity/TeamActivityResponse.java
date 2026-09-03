package com.gitlab.tirishin.temly.models.teamactivity;

import com.gitlab.tirishin.temly.models.dto.teamactivity.HourlyPulseDto;
import com.gitlab.tirishin.temly.models.dto.teamactivity.ProjectShareDto;
import com.gitlab.tirishin.temly.models.dto.teamactivity.TeamActivitySummaryDto;
import com.gitlab.tirishin.temly.models.dto.teamactivity.TeamMemberStatusDto;

import java.util.List;

public record TeamActivityResponse(
        TeamActivitySummaryDto summary,
        List<HourlyPulseDto> hourlyPulse,
        List<ProjectShareDto> projectShare,
        List<TeamMemberStatusDto> members
) {}
