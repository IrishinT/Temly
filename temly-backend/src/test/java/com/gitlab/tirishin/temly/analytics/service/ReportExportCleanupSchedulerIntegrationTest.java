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
import java.nio.file.Files;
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

    @Test
    void keepsMetadataWhenExpiredFileCannotBeDeleted(@TempDir Path directory) throws Exception {
        var storage = new ReportExportStorageService(directory);
        var scheduler = new ReportExportCleanupScheduler(exportRepository, storage);
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder().name("Team").build());
        ReportExportEntity expired = save(workspace, Instant.now().minusSeconds(1));
        Path blockedDelete = storage.resolve(expired.getStorageKey());
        Files.createDirectories(blockedDelete);
        Files.writeString(blockedDelete.resolve("keep"), "file");

        scheduler.deleteExpiredExports();

        assertThat(exportRepository.findById(expired.getId())).isPresent();
        assertThat(blockedDelete.resolve("keep")).isRegularFile();
    }

    @Test
    void processesAtMostOneHundredExportsPerRun(@TempDir Path directory) {
        var scheduler = new ReportExportCleanupScheduler(exportRepository, new ReportExportStorageService(directory));
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder().name("Team").build());
        Instant now = Instant.now();
        ReportExportEntity last = null;
        for (int i = 0; i < 101; i++) {
            last = save(workspace, now.minusSeconds(101 - i));
        }

        scheduler.deleteExpiredExports();

        assertThat(exportRepository.findAll()).extracting(ReportExportEntity::getId)
                .containsExactly(last.getId());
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
