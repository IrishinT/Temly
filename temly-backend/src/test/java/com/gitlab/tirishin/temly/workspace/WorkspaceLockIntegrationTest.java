package com.gitlab.tirishin.temly.workspace;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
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
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIME_ENTRY_LOCKED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.WORKSPACE_PROJECT_DELETE_PROHIBITED;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class WorkspaceLockIntegrationTest {

    private static final String WORKSPACE_HEADER = "X-Workspace-Id";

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
    @Autowired
    private TimeEntryRepository timeEntryRepository;
    @Autowired
    private ProjectRepository projectRepository;
    @Autowired
    private ClientRepository clientRepository;

    private WorkspaceEntity workspace;
    private UserEntity member;
    private UserEntity admin;
    private UserEntity owner;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Команда")
                .isPersonal(false)
                .editLockDays(7)
                .preventProjectDelete(true)
                .build());

        owner = saveUser("owner@company.ru");
        admin = saveUser("admin@company.ru");
        member = saveUser("member@company.ru");
        saveMembership(owner, WorkspaceRole.OWNER);
        saveMembership(admin, WorkspaceRole.ADMIN);
        saveMembership(member, WorkspaceRole.MEMBER);
    }

    @Test
    void deleteEntry_originalStartOlderThanEditLock_returnsForbidden() throws Exception {
        TimeEntryEntity oldEntry = saveEntry(member, Instant.now().minus(7, ChronoUnit.DAYS).minus(1, ChronoUnit.HOURS));
        oldEntry.setStartTime(oldEntry.getStartTime().plus(2, ChronoUnit.HOURS));
        oldEntry.setEndTime(oldEntry.getStartTime().plus(1, ChronoUnit.HOURS));
        timeEntryRepository.save(oldEntry);

        mockMvc.perform(delete("/api/v1/timer/{id}", oldEntry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(member))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(TIME_ENTRY_LOCKED));
    }

    @Test
    void deleteEntry_olderThanEditLock_byAdmin_isAllowed() throws Exception {
        TimeEntryEntity oldEntry = saveEntry(admin, Instant.now().minus(30, ChronoUnit.DAYS));

        mockMvc.perform(delete("/api/v1/timer/{id}", oldEntry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(admin))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteEntry_withinEditLock_isAllowed() throws Exception {
        TimeEntryEntity recentEntry = saveEntry(member, Instant.now().minus(1, ChronoUnit.DAYS));

        mockMvc.perform(delete("/api/v1/timer/{id}", recentEntry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(member))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteProject_whenDeletionProhibited_returnsForbidden() throws Exception {
        ClientEntity client = clientRepository.save(ClientEntity.builder()
                .workspace(workspace)
                .name("Клиент")
                .color(PaletteColor.values()[0])
                .build());
        ProjectEntity project = projectRepository.save(ProjectEntity.builder()
                .workspace(workspace)
                .client(client)
                .name("Сайт")
                .build());

        mockMvc.perform(delete("/api/v1/projects/{id}", project.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(owner))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(WORKSPACE_PROJECT_DELETE_PROHIBITED));
    }

    private TimeEntryEntity saveEntry(UserEntity user, Instant start) {
        return timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspace)
                .user(user)
                .description("Работа")
                .startTime(start)
                .endTime(start.plus(1, ChronoUnit.HOURS))
                .duration(3600L)
                .build());
    }

    private UserEntity saveUser(String email) {
        return userRepository.save(UserEntity.builder()
                .email(email)
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
    }

    private void saveMembership(UserEntity user, WorkspaceRole role) {
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(user)
                .role(role)
                .build());
    }

    private String token(UserEntity user) {
        return jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }
}
