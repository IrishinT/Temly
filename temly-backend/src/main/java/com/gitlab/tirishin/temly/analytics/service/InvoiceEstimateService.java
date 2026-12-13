package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.InvoiceEstimateRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportDimension;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryRequest;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.analytics.helper.InvoiceEstimateExcelExporter;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ReportExportBusyException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.service.ClientService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryFilter;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceTimeZoneResolver;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Semaphore;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

/**
 * Предварительный расчёт счёта в Excel: записи по проектам, внутри проекта по описанию.
 * Ставка берётся у клиента проекта, а если её нет — у пространства.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceEstimateService {

    private final ReportFilterResolver filterResolver;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceTimeZoneResolver timeZoneResolver;
    private final ClientService clientService;
    private final InvoiceEstimateExcelExporter invoiceEstimateExporter;
    private final PlatformTransactionManager transactionManager;

    @Value("${application.exports.max-concurrent-invoices}")
    private int maxConcurrentInvoices;

    private Semaphore invoiceSlots;
    private TransactionTemplate readOnlyTransaction;

    @PostConstruct
    void initializeExport() {
        invoiceSlots = new Semaphore(maxConcurrentInvoices);
        readOnlyTransaction = new TransactionTemplate(transactionManager);
        readOnlyTransaction.setReadOnly(true);
    }

    public byte[] exportInvoiceEstimate(Long currentUserId, InvoiceEstimateRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);
        WorkspaceContextHolder.requirePermission(WorkspacePermission.RATES_VIEW);

        // Счёт выставляется только одному клиенту: иначе итог смешает заказчиков
        if (request.clientIds() == null || request.clientIds().size() != 1) {
            throw new BadRequestException(INVOICE_CLIENT_REQUIRED, "Invoice estimate requires exactly one client");
        }

        if (!invoiceSlots.tryAcquire()) {
            throw new ReportExportBusyException();
        }

        try {
            return readOnlyTransaction.execute(status -> generateInvoice(currentUserId, request));
        } finally {
            invoiceSlots.release();
        }
    }

    private byte[] generateInvoice(Long currentUserId, InvoiceEstimateRequest request) {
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
        TimeEntryFilter filter = filterResolver.resolve(currentUserId, reportRequest);
        List<TimeEntryEntity> entries = filterResolver.fetchRows(filter, limits.maxExportRows());
        limitsService.requireListWithin(limits.maxExportRows(), entries, EXPORT_TOO_LARGE);

        WorkspaceEntity workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(WORKSPACE_NOT_FOUND, "Workspace id=" + workspaceId + " not found"));
        ZoneId zoneId = AnalyticsUtils.parseZoneId(timeZoneResolver.resolve(workspaceId, request.tz()));

        Map<EstimateGroupKey, EstimateGroup> groups = groupEntries(entries, workspace);
        List<InvoiceEstimateExcelExporter.Section> sections = new ArrayList<>();
        long totalSeconds = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        // Разделы по проектам: внутри раздела строки по описанию, у раздела и у счёта итоги по часам и сумме
        List<InvoiceEstimateExcelExporter.Row> sectionRows = new ArrayList<>();
        String sectionName = null;
        Long sectionProjectId = null;
        boolean sectionOpen = false;
        long sectionSeconds = 0;
        BigDecimal sectionAmount = BigDecimal.ZERO;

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
     * Группы по проекту и описанию: длительность суммируем в секундах, часы считаем при выводе
     */
    private static Map<EstimateGroupKey, EstimateGroup> groupEntries(List<TimeEntryEntity> entries, WorkspaceEntity workspace) {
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
        return groups;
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
    private static BigDecimal resolveRate(ProjectEntity project, WorkspaceEntity workspace) {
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
}
