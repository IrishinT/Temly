package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.entities.WorkspacePermission;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.models.dto.reports.ReportTreeNodeDto;
import com.gitlab.tirishin.temly.models.reports.ReportSummaryRequest;
import com.gitlab.tirishin.temly.models.reports.ReportSummaryResponse;
import com.gitlab.tirishin.temly.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.services.helpers.AnalyticsUtils;
import com.gitlab.tirishin.temly.services.helpers.ReportExcelExporter;
import com.gitlab.tirishin.temly.services.helpers.ReportTreeBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;

import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReportService {

    private final TimeEntryRepository timeEntryRepository;
    private final ReportTreeBuilder reportTreeBuilder;
    private final ReportExcelExporter reportExcelExporter;

    /**
     * Построение динамического сводного отчета на основе цепочки группировки.
     */
    public ReportSummaryResponse generateSummaryReport(Long currentUserId, ReportSummaryRequest request) {
        // Валидация цепочки группировки
        if (request.groupBy() == null || request.groupBy().isEmpty()) {
            throw new BadRequestException(VALIDATION_FAILED, "Grouping chain 'groupBy' cannot be empty");
        }
        if (new HashSet<>(request.groupBy()).size() != request.groupBy().size()) {
            throw new BadRequestException(VALIDATION_FAILED, "Duplicate dimensions are not allowed in 'groupBy'");
        }

        // Выборка отфильтрованных данных
        List<TimeEntryEntity> entries = fetchReportEntries(currentUserId, request);
        ZoneId zoneId = AnalyticsUtils.parseZoneId(request.tz());

        long grandTotalSeconds = entries.stream()
                .mapToLong(AnalyticsUtils::getEffectiveDuration)
                .sum();

        // Построение рекурсивного дерева
        List<ReportTreeNodeDto> roots = reportTreeBuilder.buildTree(
                entries,
                request.groupBy(),
                0,
                grandTotalSeconds,
                zoneId
        );

        return new ReportSummaryResponse(
                grandTotalSeconds,
                entries.size(),
                roots
        );
    }

    /**
     * Экспорт отфильтрованных записей времени в плоский файл Excel (.xlsx)
     */
    public byte[] exportSummaryReportToExcel(Long currentUserId, ReportSummaryRequest request) {
        List<TimeEntryEntity> entries = fetchReportEntries(currentUserId, request);
        ZoneId zoneId = AnalyticsUtils.parseZoneId(request.tz());

        try {
            return reportExcelExporter.exportToExcel(entries, zoneId);
        } catch (IOException e) {
            log.error("Failed to generate Excel report", e);
            throw new RuntimeException(INTERNAL_SERVER_ERROR, e);
        }
    }

    private List<TimeEntryEntity> fetchReportEntries(Long currentUserId, ReportSummaryRequest request) {
        Instant from = request.from();
        Instant to = request.to();
        if (from == null || to == null) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Dates 'from' and 'to' are required");
        }
        if (!from.isBefore(to)) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Start date 'from' must be strictly before 'to'");
        }

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        // Безопасность: рядовой участник видит только свои записи
        List<Long> effectiveUserIds = request.userIds();
        if (!WorkspaceContextHolder.hasPermission(WorkspacePermission.ALL_REPORTS_VIEW)) {
            effectiveUserIds = List.of(currentUserId);
        }

        boolean hasUserFilter = effectiveUserIds != null && !effectiveUserIds.isEmpty();
        Collection<Long> userIdsParam = hasUserFilter ? effectiveUserIds : Collections.singletonList(-1L);

        boolean hasProjectFilter = request.projectIds() != null && !request.projectIds().isEmpty();
        Collection<Long> projectIdsParam = hasProjectFilter ? request.projectIds() : Collections.singletonList(-1L);

        boolean includeWithoutProject = request.includeWithoutProject() == null || request.includeWithoutProject();

        boolean hasSearchQuery = request.searchQuery() != null && !request.searchQuery().isBlank();
        String searchQuery = hasSearchQuery ? request.searchQuery().trim() : "";

        return timeEntryRepository.findAllForReport(
                workspaceId,
                from,
                to,
                hasUserFilter,
                userIdsParam,
                hasProjectFilter,
                projectIdsParam,
                includeWithoutProject,
                hasSearchQuery,
                searchQuery
        );
    }


}