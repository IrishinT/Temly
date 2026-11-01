package com.gitlab.tirishin.temly.analytics.dto.report;

import com.gitlab.tirishin.temly.analytics.dto.dashboard.ClientShareDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.TimelineDayDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.UserShareDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.UserTimelineDayDto;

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