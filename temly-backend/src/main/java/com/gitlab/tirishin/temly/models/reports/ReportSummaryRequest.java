package com.gitlab.tirishin.temly.models.reports;

import com.gitlab.tirishin.temly.models.dto.reports.ReportDimension;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record ReportSummaryRequest(
        @NotNull(message = "Start date 'from' is required")
        Instant from,

        @NotNull(message = "End date 'to' is required")
        Instant to,

        String tz,

        List<Long> clientIds,

        List<Long> projectIds,

        List<Long> userIds,

        List<Long> tagIds,

        Boolean includeWithoutProject,

        String searchQuery,

        @NotEmpty(message = "Grouping chain 'groupBy' must contain at least one dimension")
        List<@NotNull ReportDimension> groupBy
) {}