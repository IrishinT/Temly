package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportEntriesRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportEntryDto;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryResponse;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportTreeNodeDto;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.analytics.helper.DashboardCalculator;
import com.gitlab.tirishin.temly.analytics.helper.ReportTreeBuilder;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryFilter;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.timer.repo.TimeEntrySpecifications;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceTimeZoneResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

/**
 * Отчёты: сводка с деревом и вкладка «Записи».
 * Предварительный расчёт для клиента вынесен в {@link InvoiceEstimateService}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final ReportFilterResolver filterResolver;
    private final TimeEntryRepository timeEntryRepository;
    private final ReportTreeBuilder reportTreeBuilder;
    private final DashboardCalculator calculator;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceTimeZoneResolver timeZoneResolver;

    public ReportSummaryResponse generateSummaryReport(Long currentUserId, ReportSummaryRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        if (request.groupBy() == null || request.groupBy().isEmpty()) {
            throw new BadRequestException(VALIDATION_FAILED, "Grouping chain 'groupBy' cannot be empty");
        }
        if (new HashSet<>(request.groupBy()).size() != request.groupBy().size()) {
            throw new BadRequestException(VALIDATION_FAILED, "Duplicate dimensions are not allowed in 'groupBy'");
        }

        TimeEntryFilter filter = filterResolver.resolve(currentUserId, request);
        List<TimeEntryEntity> entries = filterResolver.fetchRows(filter, limits.maxReportRows());
        limitsService.requireListWithin(limits.maxReportRows(), entries, REPORT_TOO_LARGE);
        ZoneId zoneId = resolveZone(request.tz());

        long grandTotalSeconds = entries.stream()
                .mapToLong(AnalyticsUtils::getEffectiveDuration)
                .sum();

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

    /**
     * Постраничный список записей любых участников для вкладки «Записи».
     * Доступен тем, кто видит отчёты (ALL_REPORTS_VIEW). Правка записей требует TIME_ENTRIES_MANAGE_ALL.
     */
    public Page<ReportEntryDto> generateEntriesPage(Long currentUserId, ReportEntriesRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        TimeEntryFilter filter = filterResolver.resolve(currentUserId, request);
        return timeEntryRepository.findAll(
                TimeEntrySpecifications.finishedMatching(filter),
                PageRequest.of(request.page(), request.size(), Sort.by(Sort.Direction.DESC, "startTime"))
        ).map(ReportEntryDto::fromEntity);
    }

    private ZoneId resolveZone(String tz) {
        return AnalyticsUtils.parseZoneId(
                timeZoneResolver.resolve(WorkspaceContextHolder.getRequiredWorkspaceId(), tz)
        );
    }
}
