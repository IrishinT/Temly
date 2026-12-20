package com.gitlab.tirishin.temly.timer;

import com.gitlab.tirishin.temly.security.WorkspaceContext;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.WorkspaceContextFilter;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryAuditResponse;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditAction;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditLogEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryAuditLogRepository;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.timer.service.TimeEntryAuditService;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.sql.Timestamp;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class TimeEntryAuditServiceIntegrationTest {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private UserRepository userRepository;
    @Autowired private WorkspaceRepository workspaceRepository;
    @Autowired private WorkspaceMemberRepository workspaceMemberRepository;
    @Autowired private TimeEntryAuditLogRepository auditLogRepository;
    @Autowired private TimeEntryRepository timeEntryRepository;
    @Autowired private TimeEntryAuditService auditService;
    @Autowired private JwtService jwtService;
    @Autowired private MockMvc mockMvc;

    private UserEntity actor;
    private UserEntity member;
    private WorkspaceEntity workspace;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
        actor = userRepository.save(UserEntity.builder()
                .email("audit@company.ru")
                .passwordHash("hash")
                .firstName("Alex")
                .lastName("Example")
                .isVerified(true)
                .build());
        member = userRepository.save(UserEntity.builder()
                .email("member@company.ru")
                .passwordHash("hash")
                .firstName("Sam")
                .lastName("Member")
                .isVerified(true)
                .build());
        workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Team")
                .isPersonal(false)
                .build());
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace).user(member).role(WorkspaceRole.MEMBER).build());
    }

    @AfterEach
    void clearWorkspaceContext() {
        WorkspaceContextHolder.clear();
    }

    @Test
    void updateRecordsChangedFieldsAndDoesNotRecordNoOp() {
        TimeEntryEntity entry = entry(workspace, "Original", Instant.parse("2026-01-02T03:04:05Z"));
        TimeEntryAuditService.Snapshot before = auditService.snapshot(entry);

        entry.setDescription("Corrected");
        entry.setEndTime(Instant.parse("2026-01-02T04:04:05Z"));
        entry.setDuration(3600L);
        auditService.recordUpdated(entry, actor.getId(), before);

        auditService.recordUpdated(entry, actor.getId(), auditService.snapshot(entry));

        List<TimeEntryAuditLogEntity> logs = auditLogRepository.findAll();
        assertThat(logs).hasSize(1);
        var changes = logs.getFirst().getChanges();
        assertThat(logs.getFirst().getAction()).isEqualTo(TimeEntryAuditAction.UPDATED);
        assertThat(changes.description().oldValue()).isEqualTo("Original");
        assertThat(changes.description().newValue()).isEqualTo("Corrected");
        assertThat(changes.endTime().newValue()).isEqualTo("2026-01-02T04:04:05Z");
        assertThat(changes.duration().newValue()).isEqualTo(3600);
        assertThat(changes.startTime()).isNull();
        assertThat(changes.projectId()).isNull();
        assertThat(changes.tagIds()).isNull();
    }

    @Test
    void recordsLifecycleActionsAndHistoryIsScopedToCurrentWorkspace() {
        TimeEntryEntity entry = entry(workspace, "Task", Instant.parse("2026-02-03T08:00:00Z"));
        auditService.recordCreated(entry, actor.getId());
        TimeEntryEntity anotherEntry = timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspace).user(actor).description("Another task")
                .startTime(Instant.parse("2026-02-03T10:00:00Z"))
                .endTime(Instant.parse("2026-02-03T11:00:00Z")).duration(3600L).build());
        auditService.recordCreated(anotherEntry, actor.getId());
        TimeEntryAuditService.Snapshot running = auditService.snapshot(entry);

        entry.setEndTime(Instant.parse("2026-02-03T09:00:00Z"));
        entry.setDuration(3600L);
        auditService.recordTimerStopped(entry, actor.getId(), running);
        auditService.recordDeleted(entry, actor.getId());

        WorkspaceEntity otherWorkspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Other")
                .isPersonal(false)
                .build());
        TimeEntryEntity otherEntry = timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(otherWorkspace)
                .user(actor)
                .description("Other task")
                .startTime(Instant.parse("2026-02-04T08:00:00Z"))
                .endTime(Instant.parse("2026-02-04T09:00:00Z"))
                .duration(3600L)
                .build());
        auditService.recordCreated(otherEntry, actor.getId());
        jdbc.update("UPDATE time_entry_audit_log SET time_entry_id = ? WHERE workspace_id = ?",
                entry.getId(), otherWorkspace.getId());
        jdbc.update("UPDATE time_entry_audit_log SET changed_at = ? WHERE workspace_id = ? AND time_entry_id = ?",
                Timestamp.from(Instant.parse("2026-02-05T00:00:00Z")), workspace.getId(), entry.getId());

        WorkspaceContextHolder.setContext(new WorkspaceContext(workspace.getId(), WorkspaceRole.OWNER, false));
        var history = auditService.getHistory(entry.getId(), PageRequest.of(0, 20));

        assertThat(history.getContent())
                .extracting(TimeEntryAuditResponse::action)
                .containsExactly(TimeEntryAuditAction.DELETED, TimeEntryAuditAction.TIMER_STOPPED,
                        TimeEntryAuditAction.CREATED);
        assertThat(history.getContent().get(1).changes().description()).isNull();
        assertThat(history.getContent().get(1).changes().startTime()).isNull();
        assertThat(history.getContent().get(1).changes().endTime().newValue()).isEqualTo("2026-02-03T09:00:00Z");
        assertThat(history.getContent().get(1).changes().duration().newValue()).isEqualTo(3600);
    }

    @Test
    void historyRequiresAuditPermissionAndWorkspaceContext() throws Exception {
        TimeEntryEntity entry = entry(workspace, "Task", Instant.parse("2026-02-03T08:00:00Z"));
        auditService.recordCreated(entry, actor.getId());

        assertThatThrownBy(() -> auditService.getHistory(entry.getId(), PageRequest.of(0, 10)))
                .isInstanceOf(com.gitlab.tirishin.temly.common.exception.AccessDeniedException.class);

        mockMvc.perform(get("/api/v1/timer/{id}/audit", entry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken(
                                member.getId(), member.getEmail(), member.getTokenVersion()))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void auditPermissionUsesRoleInSelectedWorkspace() throws Exception {
        TimeEntryEntity entry = entry(workspace, "Task", Instant.parse("2026-02-03T08:00:00Z"));
        auditService.recordCreated(entry, actor.getId());
        WorkspaceEntity secondWorkspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Second team")
                .isPersonal(false)
                .build());
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(secondWorkspace).user(member).role(WorkspaceRole.ADMIN).build());
        String token = jwtService.generateToken(member.getId(), member.getEmail(), member.getTokenVersion());

        mockMvc.perform(get("/api/v1/timer/{id}/audit", entry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/timer/{id}/audit", entry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, secondWorkspace.getId()))
                .andExpect(status().isOk());
    }

    @Test
    void historyCapsPageSizeAndKeepsPagesDisjoint() {
        TimeEntryEntity entry = entry(workspace, "Task", Instant.parse("2026-02-03T08:00:00Z"));
        for (int i = 0; i < 12; i++) {
            auditService.recordCreated(entry, actor.getId());
        }
        WorkspaceContextHolder.setContext(new WorkspaceContext(workspace.getId(), WorkspaceRole.OWNER, false));

        var firstPage = auditService.getHistory(entry.getId(), PageRequest.of(0, 50));
        var secondPage = auditService.getHistory(entry.getId(), PageRequest.of(1, 50));

        assertThat(firstPage.getContent()).hasSize(10);
        assertThat(firstPage.getTotalElements()).isEqualTo(12);
        assertThat(secondPage.getContent()).hasSize(2);
        assertThat(firstPage.getContent()).extracting(TimeEntryAuditResponse::id)
                .doesNotContainAnyElementsOf(secondPage.getContent().stream().map(TimeEntryAuditResponse::id).toList());
    }

    private TimeEntryEntity entry(WorkspaceEntity owner, String description, Instant start) {
        return timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(owner)
                .user(actor)
                .description(description)
                .startTime(start)
                .build());
    }
}
