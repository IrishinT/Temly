package com.gitlab.tirishin.temly.timer;

import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.timer.service.TimeEntryRetentionScheduler;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Удаление по сроку хранения на реальных записях: старая завершённая запись уходит,
 * запущенный таймер и свежая запись остаются.
 */
@IntegrationTest
@TestPropertySource(properties = "application.limits.retention-days=30")
class TimeEntryRetentionIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private WorkspaceRepository workspaceRepository;
    @Autowired
    private TimeEntryRepository timeEntryRepository;
    @Autowired
    private TimeEntryRetentionScheduler retentionScheduler;

    private UserEntity user;
    private WorkspaceEntity workspace;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
        user = userRepository.save(UserEntity.builder()
                .email("owner@company.ru")
                .passwordHash("hash")
                .isVerified(true)
                .build());
        workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Personal")
                .isPersonal(true)
                .build());
    }

    @Test
    void deletesOnlyFinishedEntriesOlderThanRetention() {
        Instant now = Instant.now();
        Long oldFinished = save(now.minus(Duration.ofDays(60)), now.minus(Duration.ofDays(60)).plus(Duration.ofHours(1)));
        Long oldRunning = save(now.minus(Duration.ofDays(60)), null);
        Long recentFinished = save(now.minus(Duration.ofDays(1)), now.minus(Duration.ofDays(1)).plus(Duration.ofHours(1)));

        retentionScheduler.deleteExpiredEntries();

        assertFalse(timeEntryRepository.existsById(oldFinished), "старая завершённая запись должна удалиться");
        assertTrue(timeEntryRepository.existsById(oldRunning), "запущенный таймер не трогаем");
        assertTrue(timeEntryRepository.existsById(recentFinished), "свежая запись остаётся");
    }

    private Long save(Instant start, Instant end) {
        TimeEntryEntity entry = timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspace)
                .user(user)
                .startTime(start)
                .endTime(end)
                .build());
        return entry.getId();
    }
}
