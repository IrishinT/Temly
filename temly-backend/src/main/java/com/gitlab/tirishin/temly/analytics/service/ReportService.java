package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.InvoiceEstimateRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportDimension;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryResponse;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportTreeNodeDto;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.analytics.helper.DashboardCalculator;
import com.gitlab.tirishin.temly.analytics.helper.InvoiceEstimateExcelExporter;
import com.gitlab.tirishin.temly.analytics.helper.ReportExcelExporter;
import com.gitlab.tirishin.temly.analytics.helper.ReportTreeBuilder;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.service.ClientService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceTimeZoneResolver;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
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
    private final WorkspaceTimeZoneResolver timeZoneResolver;
    private final WorkspaceRepository workspaceRepository;
    private final ClientService clientService;
    private final InvoiceEstimateExcelExporter invoiceEstimateExporter;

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
        ZoneId zoneId = AnalyticsUtils.parseZoneId(
                timeZoneResolver.resolve(WorkspaceContextHolder.getRequiredWorkspaceId(), request.tz())
        );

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
        ZoneId zoneId = AnalyticsUtils.parseZoneId(
                timeZoneResolver.resolve(WorkspaceContextHolder.getRequiredWorkspaceId(), request.tz())
        );

        try {
            return reportExcelExporter.exportToExcel(entries, zoneId);
        } catch (IOException e) {
            log.error("Failed to generate Excel report", e);
            throw new RuntimeException(INTERNAL_SERVER_ERROR, e);
        }
    }

    /**
     * Предварительный расчёт в Excel: записи группируются по проекту, внутри проекта по описанию.
     * Ставка строки: ставка клиента проекта, если задана, иначе ставка пространства.
     */
    public byte[] exportInvoiceEstimate(Long currentUserId, InvoiceEstimateRequest request) {
        // Счёт выставляется только одному клиенту: иначе итог смешает заказчиков
        if (request.clientIds() == null || request.clientIds().size() != 1) {
            throw new BadRequestException(INVOICE_CLIENT_REQUIRED, "Invoice estimate requires exactly one client");
        }

        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);
        WorkspaceContextHolder.requirePermission(WorkspacePermission.RATES_VIEW);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ReportSummaryRequest reportRequest = new ReportSummaryRequest(
                request.from(),
                request.to(),
                request.tz(),
                request.clientIds(),
                request.projectIds(),
                request.userIds(),
                request.tagIds(),
                request.includeWithoutProject(),
                request.searchQuery(),
                List.of(ReportDimension.PROJECT)
        );
        List<TimeEntryEntity> entries = fetchReportEntries(
                currentUserId, reportRequest, limitsService.rowsPage(limits.maxExportRows())
        );
        limitsService.requireListWithin(limits.maxExportRows(), entries, EXPORT_TOO_LARGE);

        WorkspaceEntity workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(WORKSPACE_NOT_FOUND, "Workspace id=" + workspaceId + " not found"));
        ZoneId zoneId = AnalyticsUtils.parseZoneId(timeZoneResolver.resolve(workspaceId, request.tz()));

        // Группы: проект и описание. Длительность суммируем в секундах, часы считаем при выводе
        Map<EstimateGroupKey, EstimateGroup> groups = new HashMap<>();
        for (TimeEntryEntity entry : entries) {
            ProjectEntity project = entry.getProject();
            String description = entry.getDescription() == null ? "" : entry.getDescription().trim();
            EstimateGroupKey key = new EstimateGroupKey(
                    project != null ? project.getId() : null,
                    project != null ? project.getName() : null,
                    description
            );
            groups.computeIfAbsent(key, k -> new EstimateGroup(resolveRate(project, workspace)))
                    .addSeconds(AnalyticsUtils.getEffectiveDuration(entry));
        }

        // Разделы по проектам: внутри раздела строки по описанию, у раздела и у счёта итоги по часам и сумме
        List<InvoiceEstimateExcelExporter.Section> sections = new ArrayList<>();
        List<InvoiceEstimateExcelExporter.Row> sectionRows = new ArrayList<>();
        String sectionName = null;
        Long sectionProjectId = null;
        boolean sectionOpen = false;
        long sectionSeconds = 0;
        BigDecimal sectionAmount = BigDecimal.ZERO;
        long totalSeconds = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        List<Map.Entry<EstimateGroupKey, EstimateGroup>> sorted = groups.entrySet().stream()
                .sorted(Map.Entry.<EstimateGroupKey, EstimateGroup>comparingByKey(ESTIMATE_ORDER))
                .toList();
        for (Map.Entry<EstimateGroupKey, EstimateGroup> group : sorted) {
            EstimateGroupKey key = group.getKey();
            EstimateGroup value = group.getValue();

            if (!sectionOpen || !Objects.equals(key.projectId(), sectionProjectId)) {
                if (sectionOpen) {
                    sections.add(new InvoiceEstimateExcelExporter.Section(
                            sectionName, sectionRows, hoursOf(sectionSeconds), sectionAmount));
                }
                sectionRows = new ArrayList<>();
                sectionName = key.projectName();
                sectionProjectId = key.projectId();
                sectionSeconds = 0;
                sectionAmount = BigDecimal.ZERO;
                sectionOpen = true;
            }

            BigDecimal hours = hoursOf(value.seconds);
            BigDecimal amount = hours.multiply(value.rate).setScale(2, RoundingMode.HALF_UP);
            sectionRows.add(new InvoiceEstimateExcelExporter.Row(
                    key.description().isEmpty() ? null : key.description(),
                    hours,
                    value.rate,
                    amount
            ));
            sectionSeconds += value.seconds;
            sectionAmount = sectionAmount.add(amount);
            totalSeconds += value.seconds;
            totalAmount = totalAmount.add(amount);
        }
        if (sectionOpen) {
            sections.add(new InvoiceEstimateExcelExporter.Section(
                    sectionName, sectionRows, hoursOf(sectionSeconds), sectionAmount));
        }
        BigDecimal totalHours = hoursOf(totalSeconds);

        List<Long> clientIds = request.clientIds();
        String buyerName = clientIds != null && clientIds.size() == 1
                ? clientService.findClientOrThrow(workspaceId, clientIds.get(0)).getName()
                : "";

        InvoiceEstimateExcelExporter.Document document = new InvoiceEstimateExcelExporter.Document(
                LocalDate.now(zoneId),
                request.from().atZone(zoneId).toLocalDate(),
                request.to().minusSeconds(1).atZone(zoneId).toLocalDate(),
                workspace.getCompanyName(),
                workspace.getCompanyTaxId(),
                workspace.getCompanyAddress(),
                buyerName,
                workspace.getCurrencyCode(),
                sections,
                totalHours,
                totalAmount
        );

        try {
            return invoiceEstimateExporter.export(document);
        } catch (IOException e) {
            log.error("Failed to generate invoice estimate", e);
            throw new RuntimeException(INTERNAL_SERVER_ERROR, e);
        }
    }

    /**
     * Часы из секунд с округлением до сотых
     */
    private static BigDecimal hoursOf(long seconds) {
        return BigDecimal.valueOf(seconds).divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
    }

    /**
     * Ставка для группы: ставка клиента проекта, иначе ставка пространства. Если не задана ни одна, расчёт невозможен
     */
    private BigDecimal resolveRate(ProjectEntity project, WorkspaceEntity workspace) {
        BigDecimal clientRate = project != null && project.getClient() != null
                ? project.getClient().getHourlyRate()
                : null;
        BigDecimal rate = clientRate != null ? clientRate : workspace.getHourlyRate();
        if (rate == null) {
            throw new BadRequestException(HOURLY_RATE_NOT_SET, "No hourly rate for client or workspace");
        }
        return rate;
    }

    private record EstimateGroupKey(Long projectId, String projectName, String description) {}

    private static final class EstimateGroup {
        private final BigDecimal rate;
        private long seconds;

        private EstimateGroup(BigDecimal rate) {
            this.rate = rate;
        }

        private void addSeconds(long value) {
            this.seconds += value;
        }
    }

    /**
     * Порядок строк: сначала проекты по названию, записи без проекта в конце, внутри проекта по описанию
     */
    private static final Comparator<EstimateGroupKey> ESTIMATE_ORDER = Comparator
            .comparing((EstimateGroupKey k) -> k.projectName() == null)
            .thenComparing(EstimateGroupKey::projectName, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(EstimateGroupKey::description);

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