package com.gitlab.tirishin.temly.analytics.dto.report;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Постраничный список записей времени для вкладки «Записи» отчётов.
 * Фильтры совпадают с отчётом; группировки нет.
 */
public record ReportEntriesRequest(
        @NotNull(message = "Start date 'from' is required")
        Instant from,

        @NotNull(message = "End date 'to' is required")
        Instant to,

        List<Long> clientIds,

        List<Long> projectIds,

        List<Long> userIds,

        List<Long> tagIds,

        Boolean includeWithoutProject,

        @Size(max = 255, message = "Exceeded max searchQuery length")
        String searchQuery,

        @Min(value = 0, message = "Page must be non-negative")
        int page,

        @Min(value = 1, message = "Page size must be at least 1")
        @Max(value = 100, message = "Page size must not exceed 100")
        int size
) {}