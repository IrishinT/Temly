package com.gitlab.tirishin.temly.models.reports;

import com.gitlab.tirishin.temly.models.dto.reports.ReportTreeNodeDto;

import java.util.List;

public record ReportSummaryResponse(
        long grandTotalSeconds,
        long totalEntriesCount,
        List<ReportTreeNodeDto> roots
) {}
