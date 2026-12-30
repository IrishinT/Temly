package com.gitlab.tirishin.temly.timer;

import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.WorkspaceContextFilter;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.sql.Timestamp;
import java.time.temporal.ChronoUnit;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ENTRY_IN_FUTURE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.INVALID_TIME_RANGE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ENTRY_TOO_OLD;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.PROJECT_ARCHIVED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.PROJECT_NOT_FOUND;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.DAILY_ENTRIES_LIMIT_REACHED;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@TestPropertySource(properties = "application.limits.max-entries-per-user-per-day=1")
class TimeEntryFutureIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private WorkspaceRepository workspaceRepository;
    @Autowired
    private WorkspaceMemberRepository workspaceMemberRepository;

    private String token;
    private Long workspaceId;
    private Long userId;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        UserEntity user = userRepository.save(UserEntity.builder()
                .email("user@company.ru")
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Personal")
                .isPersonal(true)
                .build());
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(user)
                .role(WorkspaceRole.OWNER)
                .build());

        workspaceId = workspace.getId();
        userId = user.getId();
        token = jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }

    @Test
    void manualEntry_rejectsEndTimeInTheFuture() throws Exception {
        Instant start = Instant.now().plus(1, ChronoUnit.HOURS);
        Instant end = Instant.now().plus(2, ChronoUnit.HOURS);

        mockMvc.perform(post("/api/v1/timer/create")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"startTime":"%s","endTime":"%s"}
                                """.formatted(start, end)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ENTRY_IN_FUTURE));
    }

    @Test
    void manualEntry_rejectsZeroLengthInterval() throws Exception {
        Instant same = Instant.now().minus(1, ChronoUnit.HOURS);
        mockMvc.perform(post("/api/v1/timer/create")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startTime\":\"%s\",\"endTime\":\"%s\"}".formatted(same, same)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(INVALID_TIME_RANGE));
    }

    @Test
    void manualEntry_rejectsStartBeforeSupportedDate() throws Exception {
        mockMvc.perform(post("/api/v1/timer/create")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startTime\":\"1999-12-31T23:59:59Z\",\"endTime\":\"2000-01-01T01:00:00Z\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ENTRY_TOO_OLD));
    }

    @Test
    void manualEntry_rejectsArchivedAndForeignWorkspaceProjects() throws Exception {
        Long localClient = jdbc.queryForObject("INSERT INTO clients(workspace_id,name,color_id) VALUES (?, 'Local', 'COLOR_01') RETURNING id", Long.class, workspaceId);
        Long archivedProject = jdbc.queryForObject("INSERT INTO projects(workspace_id,client_id,name,is_archived) VALUES (?, ?, 'Archived', true) RETURNING id", Long.class, workspaceId, localClient);
        Long foreignWorkspace = jdbc.queryForObject("INSERT INTO workspaces(name,is_personal) VALUES ('Foreign', true) RETURNING id", Long.class);
        Long foreignClient = jdbc.queryForObject("INSERT INTO clients(workspace_id,name,color_id) VALUES (?, 'Foreign client', 'COLOR_01') RETURNING id", Long.class, foreignWorkspace);
        Long foreignProject = jdbc.queryForObject("INSERT INTO projects(workspace_id,client_id,name,is_archived) VALUES (?, ?, 'Foreign project', false) RETURNING id", Long.class, foreignWorkspace, foreignClient);
        Instant start = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant end = start.plus(30, ChronoUnit.MINUTES);

        createEntry(archivedProject, start, end).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(PROJECT_ARCHIVED));
        createEntry(foreignProject, start, end).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(PROJECT_NOT_FOUND));
    }

    @Test
    void manualEntry_rejectsStartMoreThan24HoursAgo() throws Exception {
        Instant start = Instant.now().minus(24, ChronoUnit.HOURS).minusSeconds(1);
        createEntry(null, start, start.plus(1, ChronoUnit.HOURS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ENTRY_TOO_OLD));
    }

    @Test
    void manualEntryEnforcesDailyLimitAtUtcDayBoundary() throws Exception {
        Instant start = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant dayStart = start.truncatedTo(ChronoUnit.DAYS);
        Timestamp existingStart = Timestamp.from(dayStart);
        jdbc.update("""
                INSERT INTO time_entries(workspace_id,user_id,start_time,original_start_time,end_time,duration,updated_by)
                VALUES (?,?,?,?,?,?,?)
                """, workspaceId, userId, existingStart, existingStart,
                Timestamp.from(dayStart.plus(30, ChronoUnit.MINUTES)), 1800L, userId);
        createEntry(null, start, start.plus(30, ChronoUnit.MINUTES))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(DAILY_ENTRIES_LIMIT_REACHED));
    }

    private org.springframework.test.web.servlet.ResultActions createEntry(Long projectId, Instant start, Instant end) throws Exception {
        return mockMvc.perform(post("/api/v1/timer/create")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":%s,\"startTime\":\"%s\",\"endTime\":\"%s\"}"
                        .formatted(projectId == null ? "null" : projectId, start, end)));
    }
}
