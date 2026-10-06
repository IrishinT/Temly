package com.gitlab.tirishin.temly.models.dto.reports;

import com.gitlab.tirishin.temly.models.timer.TimeEntryResponse;

import java.util.List;

/**
 * Рекурсивный узел дерева динамического отчета (Composite Tree Node).
 */
public record ReportTreeNodeDto(
        ReportDimension dimension,
        Long id,
        String label,
        long totalDurationSeconds,
        double percentage,
        long entriesCount,
        List<ReportTreeNodeDto> children,
        List<TimeEntryResponse> entries
) {}
