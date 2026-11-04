package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryResponse;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportTreeNodeDto;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.analytics.helper.DashboardCalculator;
import com.gitlab.tirishin.temly.analytics.helper.ReportExcelExporter;
import com.gitlab.tirishin.temly.analytics.helper.ReportTreeBuilder;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReportService {

    private final TimeEntryRepository timeEntryRepository;
    private final ReportTreeBuilder reportTreeBuilder;
    private final ReportExcelExporter reportExcelExporter;
    private final DashboardCalculator calculator;
    private final LimitsService limitsService;
    private final LimitsProperties limits;

    public ReportSummaryResponse generateSummaryReport(Long currentUserId, ReportSummaryRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        if (request.groupBy() == null || request.groupBy().isEmpty()) {
            throw new BadRequestException(VALIDATION_FAILED, "Grouping chain 'groupBy' cannot be empty");
        }
        if (new HashSet<>(request.groupBy()).size() != request.groupBy().size()) {
            throw new BadRequestException(VALIDATION_FAILED, "Duplicate dimensions are not allowed in 'groupBy'");
        }

        List<TimeEntryEntity> entries = fetchReportEntries(currentUserId, request, limitsService.rowsPage(limits.maxReportRows()));
        limitsService.requireListWithin(limits.maxReportRows(), entries, REPORT_TOO_LARGE);
        ZoneId zoneId = AnalyticsUtils.parseZoneId(request.tz());

        long grandTotalSeconds = entries.stream()
                .mapToLong(AnalyticsUtils::getEffectiveDuration)
                .sum();

        // Построение дерева таблицы
        List<ReportTreeNodeDto> roots = reportTreeBuilder.buildTree(
                entries,
                request.groupBy(),
                0,
                grandTotalSeconds,
                zoneId
        );

        // Расчет 4-х графиков для сводки наверху страницы
        return new ReportSummaryResponse(
                grandTotalSeconds,
                entries.size(),
                roots,
                calculator.calculateNestedClientShares(entries),
                calculator.calculateUserShares(entries),
                calculator.calculateTimeline(entries, request.from(), request.to(), zoneId),
                calculator.calculateUserTimeline(entries, request.from(), request.to(), zoneId)
        );
    }

    public byte[] exportSummaryReportToExcel(Long currentUserId, ReportSummaryRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        List<TimeEntryEntity> entries = fetchReportEntries(currentUserId, request, limitsService.rowsPage(limits.maxExportRows()));
        limitsService.requireListWithin(limits.maxExportRows(), entries, EXPORT_TOO_LARGE);
        ZoneId zoneId = AnalyticsUtils.parseZoneId(request.tz());

        try {
            return reportExcelExporter.exportToExcel(entries, zoneId);
        } catch (IOException e) {
            log.error("Failed to generate Excel report", e);
            throw new RuntimeException(INTERNAL_SERVER_ERROR, e);
        }
    }

    private List<TimeEntryEntity> fetchReportEntries(Long currentUserId, ReportSummaryRequest request, Pageable page) {
        Instant from = request.from();
        Instant to = request.to();
        if (from == null || to == null || !from.isBefore(to)) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Start date 'from' must be strictly before 'to'");
        }

        limitsService.requireReportRangeWithinLimit(from, to);

        if (request.clientIds() != null) {
            limitsService.requireListWithin(limits.maxFilterItems(), request.clientIds(), BATCH_TOO_LARGE);
        }
        if (request.projectIds() != null) {
            limitsService.requireListWithin(limits.maxFilterItems(), request.projectIds(), BATCH_TOO_LARGE);
        }
        if (request.userIds() != null) {
            limitsService.requireListWithin(limits.maxFilterItems(), request.userIds(), BATCH_TOO_LARGE);
        }
        if (request.tagIds() != null) {
            limitsService.requireListWithin(limits.maxFilterItems(), request.tagIds(), BATCH_TOO_LARGE);
        }

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        // В личном пространстве отчёт строится только по своим записям
        List<Long> effectiveUserIds = request.userIds();
        if (!WorkspaceContextHolder.canViewTeamReports()) {
            effectiveUserIds = List.of(currentUserId);
        }

        boolean hasUserFilter = effectiveUserIds != null && !effectiveUserIds.isEmpty();
        Collection<Long> userIdsParam = hasUserFilter ? effectiveUserIds : Collections.singletonList(-1L);

        boolean hasClientFilter = request.clientIds() != null && !request.clientIds().isEmpty();
        Collection<Long> clientIdsParam = hasClientFilter ? request.clientIds() : Collections.singletonList(-1L);

        boolean hasProjectFilter = request.projectIds() != null && !request.projectIds().isEmpty();
        Collection<Long> projectIdsParam = hasProjectFilter ? request.projectIds() : Collections.singletonList(-1L);

        boolean hasTagFilter = request.tagIds() != null && !request.tagIds().isEmpty();
        Collection<Long> tagIdsParam = hasTagFilter ? request.tagIds() : Collections.singletonList(-1L);

        boolean includeWithoutProject = request.includeWithoutProject() == null || request.includeWithoutProject();

        boolean hasSearchQuery = request.searchQuery() != null && !request.searchQuery().isBlank();
        String searchQuery = hasSearchQuery ? request.searchQuery().trim() : "";

        return timeEntryRepository.findAllForReport(
                workspaceId,
                from,
                to,
                hasUserFilter,
                userIdsParam,
                hasClientFilter,
                clientIdsParam,
                hasProjectFilter,
                projectIdsParam,
                includeWithoutProject,
                hasTagFilter,
                tagIdsParam,
                hasSearchQuery,
                searchQuery,
                page
        );
    }
}