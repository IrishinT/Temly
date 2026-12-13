package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.entity.ReportExportEntity;
import com.gitlab.tirishin.temly.analytics.repo.ReportExportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReportExportCleanupScheduler {

    private static final int BATCH_SIZE = 100;

    private final ReportExportRepository reportExportRepository;
    private final ReportExportStorageService storageService;

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT5M")
    public void deleteExpiredExports() {
        List<ReportExportEntity> expiredExports = reportExportRepository
                .findAllByExpiresAtLessThanEqualOrWorkspaceIsNullOrderByExpiresAtAsc(
                        Instant.now(),
                        PageRequest.of(0, BATCH_SIZE)
                );

        List<ReportExportEntity> deletedFiles = new ArrayList<>();
        for (ReportExportEntity export : expiredExports) {
            try {
                storageService.delete(export.getStorageKey());
                deletedFiles.add(export);
            } catch (IOException e) {
                log.warn("Failed to delete expired report export id={}", export.getId(), e);
            }
        }

        if (!deletedFiles.isEmpty()) {
            reportExportRepository.deleteAllInBatch(deletedFiles);
            log.info("Deleted {} expired report export files", deletedFiles.size());
        }
    }
}
