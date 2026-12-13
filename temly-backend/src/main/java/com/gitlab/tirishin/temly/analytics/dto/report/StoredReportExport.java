package com.gitlab.tirishin.temly.analytics.dto.report;

import java.nio.file.Path;

public record StoredReportExport(Long id, String fileName, Path path) {}
