package com.gitlab.tirishin.temly.workspace;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.WorkspaceContextFilter;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceActivityLogRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogCleanupScheduler;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@TestPropertySource(properties = {
        "application.limits.max-activity-log-range-days=2",
        "application.limits.activity-log-retention-days=3"
})
class WorkspaceActivityLogIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired WorkspaceRepository workspaces;
    @Autowired WorkspaceMemberRepository members;
    @Autowired WorkspaceActivityLogRepository logs;
    @Autowired WorkspaceActivityLogCleanupScheduler cleanupScheduler;
    @Autowired JwtService jwt;

    private UserEntity owner;
    private UserEntity member;
    private WorkspaceEntity workspace;
    private WorkspaceEntity otherWorkspace;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
        owner = user("owner@activity.test");
        member = user("member@activity.test");
        workspace = workspace("Team one");
        otherWorkspace = workspace("Team two");
        addMember(workspace, owner, WorkspaceRole.OWNER);
        addMember(workspace, member, WorkspaceRole.MEMBER);
        addMember(otherWorkspace, owner, WorkspaceRole.OWNER);
    }

    @Test
    void successfulClientCreationIsRecordedAndRejectedCreationAddsNoEvent() throws Exception {
        mvc.perform(post("/api/v1/clients")
                        .header(HttpHeaders.AUTHORIZATION, token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme\",\"color\":\"COLOR_01\"}"))
                .andExpect(status().isCreated());

        WorkspaceActivityLogEntity event = logs.findAll().getFirst();
        assertThat(event.getWorkspace().getId()).isEqualTo(workspace.getId());
        assertThat(event.getActor().getId()).isEqualTo(owner.getId());
        assertThat(event.getEventType()).isEqualTo(WorkspaceActivityEventType.CLIENT_CREATED);
        assertThat(event.getSubjectType()).isEqualTo(WorkspaceActivitySubjectType.CLIENT);
        assertThat(event.getDetails()).containsEntry("name", "Acme");

        mvc.perform(post("/api/v1/clients")
                        .header(HttpHeaders.AUTHORIZATION, token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme\",\"color\":\"COLOR_02\"}"))
                .andExpect(status().isConflict());
        assertThat(logs.count()).isEqualTo(1);
    }

    @Test
    void activityHistoryRequiresPermissionAndIsIsolatedByWorkspace() throws Exception {
        record(workspace, owner, WorkspaceActivityEventType.CLIENT_CREATED, Instant.now());
        record(otherWorkspace, owner, WorkspaceActivityEventType.PROJECT_CREATED, Instant.now());

        mvc.perform(get("/api/v1/workspace-activity")
                        .header(HttpHeaders.AUTHORIZATION, token(member))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/workspace-activity")
                        .header(HttpHeaders.AUTHORIZATION, token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].eventType").value("CLIENT_CREATED"));
    }

    @Test
    void activityHistoryAppliesActorTypeTimeAndPageSizeFilters() throws Exception {
        Instant base = Instant.now().minusSeconds(60);
        for (int i = 0; i < 55; i++) {
            record(workspace, i % 2 == 0 ? owner : member,
                    i % 2 == 0 ? WorkspaceActivityEventType.CLIENT_CREATED : WorkspaceActivityEventType.PROJECT_CREATED,
                    base.plusSeconds(i));
        }

        mvc.perform(get("/api/v1/workspace-activity")
                        .header(HttpHeaders.AUTHORIZATION, token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(50))
                .andExpect(jsonPath("$.content[0].subjectId").value(base.plusSeconds(54).getEpochSecond()));
        mvc.perform(get("/api/v1/workspace-activity")
                        .header(HttpHeaders.AUTHORIZATION, token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .param("page", "1")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5));

        mvc.perform(get("/api/v1/workspace-activity")
                        .header(HttpHeaders.AUTHORIZATION, token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .param("actorUserId", owner.getId().toString())
                        .param("eventTypes", "CLIENT_CREATED")
                        .param("from", base.plusSeconds(20).toString())
                        .param("to", base.plusSeconds(40).toString())
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(11))
                .andExpect(jsonPath("$.content[0].actorUserId").value(owner.getId()))
                .andExpect(jsonPath("$.content[0].eventType").value("CLIENT_CREATED"))
                .andExpect(jsonPath("$.content[0].subjectId").value(base.plusSeconds(40).getEpochSecond()));

        mvc.perform(get("/api/v1/workspace-activity")
                        .header(HttpHeaders.AUTHORIZATION, token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .param("from", base.minusSeconds(3 * 24 * 60 * 60L).toString())
                        .param("to", base.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cleanupDeletesOnlyEventsOlderThanConfiguredRetention() {
        record(workspace, owner, WorkspaceActivityEventType.CLIENT_CREATED, Instant.now().minusSeconds(4 * 24 * 60 * 60L));
        record(workspace, owner, WorkspaceActivityEventType.PROJECT_CREATED, Instant.now().minusSeconds(60));

        cleanupScheduler.deleteExpiredEvents();

        assertThat(logs.count()).isEqualTo(1);
        assertThat(logs.findAll().getFirst().getEventType()).isEqualTo(WorkspaceActivityEventType.PROJECT_CREATED);
    }

    private void record(WorkspaceEntity target, UserEntity actor, WorkspaceActivityEventType type, Instant occurredAt) {
        logs.save(WorkspaceActivityLogEntity.builder().workspace(target).actor(actor).eventType(type)
                .subjectType(WorkspaceActivitySubjectType.CLIENT).subjectId(occurredAt.getEpochSecond()).details(Map.of("test", true))
                .occurredAt(occurredAt).build());
    }

    private UserEntity user(String email) {
        return users.save(UserEntity.builder().email(email).passwordHash("hash").firstName("Test")
                .lastName("User").isVerified(true).build());
    }

    private WorkspaceEntity workspace(String name) {
        return workspaces.save(WorkspaceEntity.builder().name(name).isPersonal(false).build());
    }

    private void addMember(WorkspaceEntity target, UserEntity user, WorkspaceRole role) {
        members.save(WorkspaceMemberEntity.builder().workspace(target).user(user).role(role).build());
    }

    private String token(UserEntity user) {
        return "Bearer " + jwt.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }
}
