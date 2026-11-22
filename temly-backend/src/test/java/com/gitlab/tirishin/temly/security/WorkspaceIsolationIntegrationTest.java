package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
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

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.NOT_A_WORKSPACE_MEMBER;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.PROJECT_NOT_FOUND;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIME_ENTRY_NOT_FOUND;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Разграничение доступа между пространствами: данные одного пространства не видны по заголовку
 * другого, и участник чужого пространства не проходит фильтр контекста
 */
@IntegrationTest
class WorkspaceIsolationIntegrationTest {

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
    private ClientRepository clientRepository;
    @Autowired
    private ProjectRepository projectRepository;
    @Autowired
    private TimeEntryRepository timeEntryRepository;

    private WorkspaceEntity workspaceA;
    private WorkspaceEntity workspaceB;
    private UserEntity userInA;
    private UserEntity userInBoth;
    private ProjectEntity projectA;
    private ProjectEntity projectB;
    private TimeEntryEntity entryA;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        workspaceA = workspaceRepository.save(WorkspaceEntity.builder().name("A").isPersonal(false).build());
        workspaceB = workspaceRepository.save(WorkspaceEntity.builder().name("B").isPersonal(false).build());

        userInA = createUser("only-a@company.ru");
        userInBoth = createUser("both@company.ru");
        addMember(workspaceA, userInA);
        addMember(workspaceA, userInBoth);
        addMember(workspaceB, userInBoth);

        ClientEntity clientA = clientRepository.save(ClientEntity.builder()
                .workspace(workspaceA)
                .name("Клиент A")
                .color(PaletteColor.values()[0])
                .build());
        ClientEntity clientB = clientRepository.save(ClientEntity.builder()
                .workspace(workspaceB)
                .name("Клиент B")
                .color(PaletteColor.values()[0])
                .build());
        projectA = projectRepository.save(ProjectEntity.builder().workspace(workspaceA).client(clientA).name("Проект A").build());
        projectB = projectRepository.save(ProjectEntity.builder().workspace(workspaceB).client(clientB).name("Проект B").build());

        Instant twoDaysAgo = Instant.now().minus(2, ChronoUnit.DAYS);
        entryA = timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspaceA)
                .user(userInBoth)
                .description("Запись в A")
                .startTime(twoDaysAgo)
                .endTime(twoDaysAgo.plus(1, ChronoUnit.HOURS))
                .duration(3600L)
                .build());
    }

    @Test
    void nonMember_withHeaderOfForeignWorkspace_isRejectedByContextFilter() throws Exception {
        mockMvc.perform(get("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOf(userInA))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceB.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(NOT_A_WORKSPACE_MEMBER));
    }

    @Test
    void removedMember_losesAccessToWorkspaceImmediately() throws Exception {
        WorkspaceMemberEntity membership = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceA.getId(), userInA.getId())
                .orElseThrow();
        workspaceMemberRepository.delete(membership);

        mockMvc.perform(get("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOf(userInA))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceA.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(NOT_A_WORKSPACE_MEMBER));
    }

    @Test
    void projectList_containsOnlyProjectsOfCurrentWorkspace() throws Exception {
        mockMvc.perform(get("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOf(userInBoth))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceB.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Проект B")));
    }

    @Test
    void projectOfForeignWorkspace_byId_isNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{id}", projectA.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOf(userInBoth))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceB.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(PROJECT_NOT_FOUND));
    }

    @Test
    void timeEntryOfForeignWorkspace_byId_isNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/timer/{id}", entryA.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOf(userInBoth))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceB.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(TIME_ENTRY_NOT_FOUND));

    }

    private UserEntity createUser(String email) {
        return userRepository.save(UserEntity.builder()
                .email(email)
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
    }

    private void addMember(WorkspaceEntity workspace, UserEntity user) {
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(user)
                .role(WorkspaceRole.MEMBER)
                .build());
    }

    private String tokenOf(UserEntity user) {
        return jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }
}
