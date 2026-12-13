package com.gitlab.tirishin.temly.analytics.dto.report;

import java.util.List;

public record ReportExportFilterSnapshot(
        String from,
        String to,
        String timeZone,
        List<Selection> clients,
        List<Selection> projects,
        List<Selection> users,
        List<Selection> tags,
        boolean includeWithoutProject,
        String searchQuery
) {
    public record Selection(Long id, String name) {}
}
