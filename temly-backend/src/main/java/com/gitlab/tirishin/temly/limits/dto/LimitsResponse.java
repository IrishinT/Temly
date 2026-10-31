package com.gitlab.tirishin.temly.limits.dto;

/**
 * Ограничения, которые пользователь видит в работе.
 */
public record LimitsResponse(
        long maxTagsPerEntry,
        long maxBackdateDays,
        long maxBatchSize,
        long maxReportRangeDays
) {
}
