package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportRequest;
import com.gitlab.tirishin.temly.analytics.entity.ReportExportEntity;
import com.gitlab.tirishin.temly.analytics.repo.ReportExportRepository;
import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContext;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.tag.TagRepository;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryFilter;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportFilterSnapshot.Selection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
@TestPropertySource(properties = "application.exports.storage-path=build/tmp/report-export-tests")
class ReportExportServiceIntegrationTest {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private UserRepository userRepository;
    @Autowired private WorkspaceRepository workspaceRepository;
    @Autowired private WorkspaceMemberRepository memberRepository;
    @Autowired private ClientRepository clientRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private TagRepository tagRepository;
    @Autowired private TimeEntryRepository timeEntryRepository;
    @Autowired private ReportExportRepository exportRepository;
    @Autowired private ReportExportService exportService;
    @Autowired private ReportExportFilterSnapshotFactory snapshotFactory;
    @Autowired private ReportExportStorageService storageService;

    private UserEntity user;
    private WorkspaceEntity workspace;
    private ClientEntity client;
    private ProjectEntity project;
    private TagEntity tag;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
        user = userRepository.save(UserEntity.builder()
                .email("export@company.ru").passwordHash("hash")
                .firstName("Alex").lastName("Example").isVerified(true).build());
        workspace = workspaceRepository.save(WorkspaceEntity.builder().name("Team").isPersonal(false).build());
        memberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace).user(user).role(WorkspaceRole.ADMIN).build());
        client = clientRepository.save(ClientEntity.builder()
                .workspace(workspace).name("Acme").color(PaletteColor.values()[0]).build());
        project = projectRepository.save(ProjectEntity.builder()
                .workspace(workspace).client(client).name("Website").build());
        tag = tagRepository.save(TagEntity.builder()
                .workspace(workspace).name("Review").color(PaletteColor.values()[0]).build());
        WorkspaceContextHolder.setContext(new WorkspaceContext(workspace.getId(), WorkspaceRole.ADMIN, false));
    }

    @AfterEach
    void clearWorkspaceContext() {
        WorkspaceContextHolder.clear();
        exportRepository.findAll().forEach(export -> {
            try {
                storageService.delete(export.getStorageKey());
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    void exportPersistsWorkbookAndMakesItAvailableInHistoryAndDownload() throws Exception {
        Instant start = Instant.now().minusSeconds(3600);
        timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspace).user(user).project(project).description("Build page")
                .tags(Set.of(tag)).startTime(start).endTime(start.plusSeconds(1800)).duration(1800L).build());
        ReportExportRequest request = new ReportExportRequest(
                start.minusSeconds(60), Instant.now().plusSeconds(60), "UTC",
                List.of(client.getId()), List.of(project.getId()), List.of(user.getId()), List.of(tag.getId()),
                false, "page", null);

        var stored = exportService.exportToExcel(user.getId(), request);
        var history = exportService.listExports();
        var download = exportService.getExportForDownload(stored.id());

        assertThat(stored.path()).isRegularFile();
        assertThat(java.nio.file.Files.size(stored.path())).isPositive();
        assertThat(history).hasSize(1);
        assertThat(history.getFirst().id()).isEqualTo(stored.id());
        assertThat(history.getFirst().filterSnapshot().clients()).containsExactly(new Selection(client.getId(), "Acme"));
        assertThat(download.path()).isEqualTo(stored.path());
        assertThat(download.fileName()).isEqualTo(stored.fileName());
    }

    @Test
    void filterSnapshotKeepsRequestedOrderAndRepresentsMissingSelections() {
        long missingId = Long.MAX_VALUE;
        TimeEntryFilter filter = new TimeEntryFilter(
                workspace.getId(), Instant.parse("2026-03-01T00:00:00Z"), Instant.parse("2026-03-02T00:00:00Z"),
                Arrays.asList(user.getId(), null, user.getId(), missingId),
                List.of(client.getId(), missingId, client.getId()),
                List.of(project.getId()), false, List.of(tag.getId()), "  page  ");

        var snapshot = snapshotFactory.create(filter, ZoneId.of("Europe/Moscow"));

        assertThat(snapshot.timeZone()).isEqualTo("Europe/Moscow");
        assertThat(snapshot.users()).containsExactly(
                new Selection(user.getId(), "Alex Example"), new Selection(missingId, null));
        assertThat(snapshot.clients()).containsExactly(
                new Selection(client.getId(), "Acme"), new Selection(missingId, null));
        assertThat(snapshot.projects()).containsExactly(new Selection(project.getId(), "Website"));
        assertThat(snapshot.tags()).containsExactly(new Selection(tag.getId(), "Review"));
        assertThat(snapshot.searchQuery()).isEqualTo("  page  ");
    }
}
