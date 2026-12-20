package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.entity.ReportExportEntity;
import com.gitlab.tirishin.temly.analytics.repo.ReportExportRepository;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class ReportExportCleanupSchedulerIntegrationTest {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private WorkspaceRepository workspaceRepository;
    @Autowired private ReportExportRepository exportRepository;

    @BeforeEach
    void clearDatabase() {
        TestDatabase.truncateAll(jdbc);
    }

    @Test
    void removesExpiredAndOrphanedExportsButKeepsLiveWorkspaceExports(@TempDir Path directory) throws Exception {
        var storage = new ReportExportStorageService(directory);
        var scheduler = new ReportExportCleanupScheduler(exportRepository, storage);
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder().name("Team").build());
        Instant now = Instant.now();
        ReportExportEntity expired = save(workspace, now.minusSeconds(1));
        ReportExportEntity orphaned = save(null, now.plusSeconds(3600));
        ReportExportEntity active = save(workspace, now.plusSeconds(3600));
        Path expiredFile = storage.store(expired.getStorageKey(), output -> output.write(1));
        Path orphanedFile = storage.store(orphaned.getStorageKey(), output -> output.write(2));
        Path activeFile = storage.store(active.getStorageKey(), output -> output.write(3));

        scheduler.deleteExpiredExports();

        assertThat(exportRepository.findAll()).extracting(ReportExportEntity::getId)
                .containsExactly(active.getId());
        assertThat(expiredFile).doesNotExist();
        assertThat(orphanedFile).doesNotExist();
        assertThat(activeFile).isRegularFile();
    }

    private ReportExportEntity save(WorkspaceEntity workspace, Instant expiresAt) {
        return exportRepository.save(ReportExportEntity.builder()
                .workspace(workspace)
                .storageKey(UUID.randomUUID())
                .fileName("report.xlsx")
                .createdAt(expiresAt.minusSeconds(7200))
                .expiresAt(expiresAt)
                .build());
    }
}
