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

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ENTRY_IN_FUTURE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.INVALID_TIME_RANGE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ENTRY_TOO_OLD;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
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
}
