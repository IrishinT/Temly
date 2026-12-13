package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportHistoryItem;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.StoredReportExport;
import com.gitlab.tirishin.temly.analytics.entity.ReportExportEntity;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.analytics.helper.ReportExcelExporter;
import com.gitlab.tirishin.temly.analytics.repo.ReportExportRepository;
import com.gitlab.tirishin.temly.common.exception.ReportExportBusyException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryFilter;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceTimeZoneResolver;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Semaphore;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.EXPORT_TOO_LARGE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.INTERNAL_SERVER_ERROR;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.RESOURCE_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportExportService {

    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("uuuu-MM-dd_HH-mm-ss");

    private final ReportFilterResolver filterResolver;
    private final ReportExcelExporter reportExcelExporter;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceTimeZoneResolver timeZoneResolver;
    private final ReportExportStorageService storageService;
    private final ReportExportFilterSnapshotFactory filterSnapshotFactory;
    private final ReportExportRepository reportExportRepository;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    @Value("${application.exports.retention-period:7d}")
    private Duration retentionPeriod;

    @Value("${application.exports.max-per-workspace}")
    private int maxExportsPerWorkspace;

    @Value("${application.exports.max-concurrent}")
    private int maxConcurrentExports;

    private Semaphore exportSlots;

    @PostConstruct
    void initializeExportSlots() {
        exportSlots = new Semaphore(maxConcurrentExports);
    }

    public StoredReportExport exportToExcel(Long currentUserId, ReportExportRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        if (!exportSlots.tryAcquire()) {
            throw new ReportExportBusyException();
        }

        try {
            return transactionTemplate.execute(status -> generateExport(currentUserId, request));
        } finally {
            exportSlots.release();
        }
    }

    @Transactional(readOnly = true)
    public List<ReportExportHistoryItem> listExports() {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        return reportExportRepository
                .findAllByWorkspace_IdAndExpiresAtAfterOrderByCreatedAtDescIdDesc(workspaceId, Instant.now())
                .stream()
                .map(this::toHistoryItem)
                .toList();
    }

    @Transactional(readOnly = true)
    public StoredReportExport getExportForDownload(Long exportId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.ALL_REPORTS_VIEW);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Instant now = Instant.now();
        ReportExportEntity export = reportExportRepository.findByIdAndWorkspace_Id(exportId, workspaceId)
                .filter(item -> item.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NOT_FOUND));

        Path path = storageService.resolve(export.getStorageKey());
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException(RESOURCE_NOT_FOUND);
        }

        return new StoredReportExport(export.getId(), export.getFileName(), path);
    }

    private ReportExportHistoryItem toHistoryItem(ReportExportEntity export) {
        UserEntity author = export.getCreatedBy();
        return new ReportExportHistoryItem(
                export.getId(),
                export.getFileName(),
                author == null ? null : author.getId(),
                author == null ? null : author.getFullName(),
                export.getCreatedAt(),
                export.getExpiresAt(),
                export.getFilterSnapshot()
        );
    }

    private StoredReportExport generateExport(Long currentUserId, ReportExportRequest request) {
        TimeEntryFilter filter = filterResolver.resolve(currentUserId, request);
        List<TimeEntryEntity> entries = filterResolver.fetchRows(filter, limits.maxExportRows());
        limitsService.requireListWithin(limits.maxExportRows(), entries, EXPORT_TOO_LARGE);
        ZoneId zoneId = resolveZone(request.tz());
        var filterSnapshot = filterSnapshotFactory.create(filter, zoneId);

        UUID storageKey = UUID.randomUUID();
        var workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceEntity workspace = entityManager.getReference(WorkspaceEntity.class, workspaceId);
        UserEntity user = entityManager.getReference(UserEntity.class, currentUserId);

        try {
            Path filePath = storageService.store(
                    storageKey,
                    output -> reportExcelExporter.writeToExcel(entries, zoneId, request.settings(), output)
            );
            entityManager.lock(workspace, LockModeType.PESSIMISTIC_WRITE);
            Instant createdAt = Instant.now();
            String fileName = buildFileName(filter, zoneId, createdAt);
            ReportExportEntity export = ReportExportEntity.builder()
                    .workspace(workspace)
                    .createdBy(user)
                    .storageKey(storageKey)
                    .fileName(fileName)
                    .createdAt(createdAt)
                    .expiresAt(createdAt.plus(retentionPeriod))
                    .filterSnapshot(filterSnapshot)
                    .build();
            ReportExportEntity savedExport = reportExportRepository.save(export);
            rotateWorkspaceExports(workspaceId);
            return new StoredReportExport(savedExport.getId(), fileName, filePath);
        } catch (IOException e) {
            deleteStoredFile(storageKey);
            log.error("Failed to generate Excel report", e);
            throw new RuntimeException(INTERNAL_SERVER_ERROR, e);
        } catch (RuntimeException e) {
            deleteStoredFile(storageKey);
            throw e;
        }
    }

    private String buildFileName(TimeEntryFilter filter, ZoneId zoneId, Instant createdAt) {
        var firstDate = filter.from().atZone(zoneId).toLocalDate();
        var lastDate = filter.to().minusNanos(1).atZone(zoneId).toLocalDate();
        String timestamp = FILE_TIMESTAMP.format(createdAt.atZone(zoneId));
        return "temly-report_%s_%s_%s.xlsx".formatted(firstDate, lastDate, timestamp);
    }

    private void rotateWorkspaceExports(Long workspaceId) {
        List<ReportExportEntity> excessExports = reportExportRepository
                .findExcessExports(workspaceId, maxExportsPerWorkspace);
        List<ReportExportEntity> removedExports = new ArrayList<>();
        for (ReportExportEntity export : excessExports) {
            try {
                storageService.delete(export.getStorageKey());
                removedExports.add(export);
            } catch (IOException e) {
                log.warn("Failed to delete rotated report export id={}", export.getId(), e);
            }
        }
        reportExportRepository.deleteAllInBatch(removedExports);
    }

    private void deleteStoredFile(UUID storageKey) {
        try {
            storageService.delete(storageKey);
        } catch (IOException cleanupError) {
            log.error("Failed to remove incomplete report export file key={}", storageKey, cleanupError);
        }
    }

    private ZoneId resolveZone(String tz) {
        return AnalyticsUtils.parseZoneId(
                timeZoneResolver.resolve(WorkspaceContextHolder.getRequiredWorkspaceId(), tz)
        );
    }
}
