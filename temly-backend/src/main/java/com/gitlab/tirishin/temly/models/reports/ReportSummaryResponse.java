package com.gitlab.tirishin.temly.models.reports;

import com.gitlab.tirishin.temly.models.dto.dashboard.ClientShareDto;
import com.gitlab.tirishin.temly.models.dto.dashboard.TimelineDayDto;
import com.gitlab.tirishin.temly.models.dto.dashboard.UserShareDto;
import com.gitlab.tirishin.temly.models.dto.dashboard.UserTimelineDayDto;
import com.gitlab.tirishin.temly.models.dto.reports.ReportTreeNodeDto;

import java.util.List;

public record ReportSummaryResponse(
        long grandTotalSeconds,
        long totalEntriesCount,
        List<ReportTreeNodeDto> tableData,
        List<ClientShareDto> clientShares,
        List<UserShareDto> userShares,
        List<TimelineDayDto> projectTimeline,
        List<UserTimelineDayDto> userTimeline
) {}