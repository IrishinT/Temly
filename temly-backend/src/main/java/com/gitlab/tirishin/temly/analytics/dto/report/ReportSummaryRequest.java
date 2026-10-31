package com.gitlab.tirishin.temly.analytics.dto.report;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record ReportSummaryRequest(
        @NotNull(message = "Start date 'from' is required")
        Instant from,

        @NotNull(message = "End date 'to' is required")
        Instant to,

        @Size(max = 64, message = "Max TZ length is 64")
        String tz,

        List<Long> clientIds,

        List<Long> projectIds,

        List<Long> userIds,

        List<Long> tagIds,

        Boolean includeWithoutProject,

        @Size(max = 255, message = "Exceeded max searchQuery length")
        String searchQuery,

        @NotEmpty(message = "Grouping chain 'groupBy' must contain at least one dimension")
        List<@NotNull ReportDimension> groupBy
) {}