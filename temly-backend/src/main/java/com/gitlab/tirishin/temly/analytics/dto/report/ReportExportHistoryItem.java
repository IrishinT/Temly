package com.gitlab.tirishin.temly.analytics.dto.report;

import java.time.Instant;

public record ReportExportHistoryItem(
        Long id,
        String fileName,
        Long createdByUserId,
        String createdByName,
        Instant createdAt,
        Instant expiresAt,
        ReportExportFilterSnapshot filterSnapshot
) {}
