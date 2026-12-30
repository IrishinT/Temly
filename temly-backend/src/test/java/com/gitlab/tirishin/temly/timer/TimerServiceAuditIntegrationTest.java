package com.gitlab.tirishin.temly.timer;

import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.WorkspaceContextFilter;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditAction;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditLogEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryAuditLogRepository;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class TimerServiceAuditIntegrationTest {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired private WorkspaceRepository workspaceRepository;
    @Autowired private WorkspaceMemberRepository memberRepository;
    @Autowired private TimeEntryRepository timeEntryRepository;
    @Autowired private TimeEntryAuditLogRepository auditLogRepository;

    private UserEntity user;
    private WorkspaceEntity workspace;
    private String token;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
        user = userRepository.save(UserEntity.builder()
                .email("timer@company.ru").passwordHash("hash")
                .firstName("Timer").lastName("User").isVerified(true).build());
        workspace = workspaceRepository.save(WorkspaceEntity.builder().name("Personal").isPersonal(true).build());
        memberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace).user(user).role(WorkspaceRole.OWNER).build());
        token = jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }

    @Test
    void startingAndStoppingTimerPersistsStateAndAuditTransitions() throws Exception {
        mockMvc.perform(post("/api/v1/timer/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Focused work\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalStartTime").isString());

        TimeEntryEntity running = timeEntryRepository.findByUserIdAndEndTimeIsNull(user.getId()).orElseThrow();
        Long entryId = running.getId();
        assertThat(running.getEndTime()).isNull();
        assertThat(running.getOriginalStartTime()).isEqualTo(running.getStartTime());
        assertThat(auditFor(entryId)).extracting(TimeEntryAuditLogEntity::getAction)
                .containsExactly(TimeEntryAuditAction.TIMER_STARTED);

        mockMvc.perform(post("/api/v1/timer/stop")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isOk());

        TimeEntryEntity finished = timeEntryRepository.findById(entryId).orElseThrow();
        assertThat(finished.getEndTime()).isNotNull();
        assertThat(finished.getOriginalStartTime()).isEqualTo(running.getStartTime());
        assertThat(finished.getDuration()).isNotNull().isGreaterThanOrEqualTo(0L);
        List<TimeEntryAuditLogEntity> logs = auditFor(entryId);
        assertThat(logs).extracting(TimeEntryAuditLogEntity::getAction)
                .containsExactly(TimeEntryAuditAction.TIMER_STOPPED, TimeEntryAuditAction.TIMER_STARTED);
        assertThat(logs.getFirst().getChanges().description()).isNull();
        assertThat(logs.getFirst().getChanges().startTime()).isNull();
        assertThat(logs.getFirst().getChanges().endTime()).isNotNull();
        assertThat(logs.getFirst().getChanges().duration()).isNotNull();
    }

    private List<TimeEntryAuditLogEntity> auditFor(Long entryId) {
        return auditLogRepository.findAllByWorkspaceIdAndTimeEntryIdOrderByChangedAtDescIdDesc(
                workspace.getId(), entryId, PageRequest.of(0, 10)).getContent();
    }
}
