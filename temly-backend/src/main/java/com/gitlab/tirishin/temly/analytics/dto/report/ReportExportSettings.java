package com.gitlab.tirishin.temly.analytics.dto.report;

import com.gitlab.tirishin.temly.common.validation.UniqueElements;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReportExportSettings(
        @NotEmpty
        @UniqueElements
        List<@NotNull ReportColumn> includedColumns,

        @NotNull
        ReportDurationFormatter durationFormatter
) {

}
