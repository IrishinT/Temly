package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportRequest;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.analytics.helper.ReportExcelExporter;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryFilter;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceTimeZoneResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.ZoneId;
import java.util.List;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.EXPORT_TOO_LARGE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.INTERNAL_SERVER_ERROR;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReportExportService {

    private final ReportFilterResolver filterResolver;
    private final ReportExcelExporter reportExcelExporter;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceTimeZoneResolver timeZoneResolver;

    public byte[] exportToExcel(Long currentUserId, ReportExportRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        TimeEntryFilter filter = filterResolver.resolve(currentUserId, request);
        List<TimeEntryEntity> entries = filterResolver.fetchRows(filter, limits.maxExportRows());
        limitsService.requireListWithin(limits.maxExportRows(), entries, EXPORT_TOO_LARGE);
        ZoneId zoneId = resolveZone(request.tz());

        try {
            return reportExcelExporter.exportToExcel(entries, zoneId, request.settings());
        } catch (IOException e) {
            log.error("Failed to generate Excel report", e);
            throw new RuntimeException(INTERNAL_SERVER_ERROR, e);
        }
    }

    private ZoneId resolveZone(String tz) {
        return AnalyticsUtils.parseZoneId(
                timeZoneResolver.resolve(WorkspaceContextHolder.getRequiredWorkspaceId(), tz)
        );
    }
}
