package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceActivityLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkspaceActivityLogCleanupScheduler {

    private static final int BATCH_SIZE = 1000;

    private final WorkspaceActivityLogRepository activityLogRepository;
    private final LimitsProperties limits;

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT5M")
    @Transactional
    public void deleteExpiredEvents() {
        long retentionDays = limits.activityLogRetentionDays();
        if (retentionDays <= 0) {
            return;
        }

        Instant cutoff = Instant.now().minus(Duration.ofDays(retentionDays));
        int deleted = activityLogRepository.deleteOldestOccurredBefore(cutoff, BATCH_SIZE);
        if (deleted > 0) {
            log.info("Workspace activity retention: deleted {} events occurred before {}", deleted, cutoff);
        }
    }
}
