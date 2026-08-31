package com.gitlab.tirishin.temly.models.dto.reports;

import java.time.Instant;

/**
 * Детальная запись времени внутри конечного (листового) узла отчета.
 */
public record ReportTimeEntryDto(
        Long id,
        String description,
        Instant startTime,
        Instant endTime,
        Long duration,
        Long projectId,
        String projectName,
        Long userId,
        String userEmail
) {}