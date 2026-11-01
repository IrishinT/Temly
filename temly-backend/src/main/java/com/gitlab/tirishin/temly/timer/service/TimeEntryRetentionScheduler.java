package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Постепенное удаление завершённых записей старше срока хранения (application.limits.retention-days).
 * Каждый запуск удаляет одну небольшую пачку и сразу завершается, поэтому БД не блокируется надолго,
 * а накопившийся хвост разбирается в течение суток. Пока срок не задан, ничего не удаляется.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimeEntryRetentionScheduler {

    private static final int BATCH_SIZE = 1000;

    private final TimeEntryRepository timeEntryRepository;
    private final LimitsProperties limits;

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT5M")
    @Transactional
    public void deleteExpiredEntries() {
        long retentionDays = limits.retentionDays();
        if (retentionDays <= 0) {
            return;
        }

        Instant cutoff = Instant.now().minus(Duration.ofDays(retentionDays));
        int deleted = timeEntryRepository.deleteOldestFinishedStartedBefore(cutoff, BATCH_SIZE);

        if (deleted > 0) {
            log.info("Retention: deleted {} time entries started before {}", deleted, cutoff);
        }
    }
}
