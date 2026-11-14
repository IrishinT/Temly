package com.gitlab.tirishin.temly.projects;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.JwtService;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ACCESS_DENIED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.CLIENT_NOT_ARCHIVED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.WORKSPACE_CLIENT_DELETE_PROHIBITED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ClientDeleteIntegrationTest {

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
    private ClientRepository clientRepository;
    @Autowired
    private ProjectRepository projectRepository;

    private WorkspaceEntity workspace;
    private UserEntity owner;
    private UserEntity member;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Команда")
                .isPersonal(false)
                .preventProjectDelete(false)
                .preventClientDelete(false)
                .build());

        owner = saveUser("owner@company.ru");
        member = saveUser("member@company.ru");
        saveMembership(owner, WorkspaceRole.OWNER);
        saveMembership(member, WorkspaceRole.MEMBER);
    }

    @Test
    void deleteClient_byMember_returnsForbiddenAndKeepsClient() throws Exception {
        ClientEntity client = saveClient(true);

        mockMvc.perform(delete("/api/v1/clients/{id}/delete", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(member))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ACCESS_DENIED));

        assertThat(clientRepository.existsById(client.getId())).isTrue();
    }

    @Test
    void deleteClient_notArchived_returnsBadRequestAndKeepsClient() throws Exception {
        ClientEntity client = saveClient(false);

        mockMvc.perform(delete("/api/v1/clients/{id}/delete", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(owner))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(CLIENT_NOT_ARCHIVED));

        assertThat(clientRepository.existsById(client.getId())).isTrue();
    }

    @Test
    void deleteClient_archivedWithProjects_returnsClientWithProjectsAndDeletesBoth() throws Exception {
        ClientEntity client = saveClient(true);
        ProjectEntity project = projectRepository.save(ProjectEntity.builder()
                .workspace(workspace)
                .client(client)
                .name("Сайт")
                .build());

        mockMvc.perform(delete("/api/v1/clients/{id}/delete", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(owner))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(client.getId()))
                .andExpect(jsonPath("$.projects[0].name").value("Сайт"));

        assertThat(clientRepository.existsById(client.getId())).isFalse();
        assertThat(projectRepository.existsById(project.getId())).isFalse();
    }

    @Test
    void deleteClient_whenDeletionProhibited_returnsForbiddenAndKeepsClient() throws Exception {
        workspace.setPreventClientDelete(true);
        workspaceRepository.save(workspace);
        ClientEntity client = saveClient(true);

        mockMvc.perform(delete("/api/v1/clients/{id}/delete", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(owner))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(WORKSPACE_CLIENT_DELETE_PROHIBITED));

        assertThat(clientRepository.existsById(client.getId())).isTrue();
    }

    private ClientEntity saveClient(boolean archived) {
        return clientRepository.save(ClientEntity.builder()
                .workspace(workspace)
                .name("Клиент")
                .color(PaletteColor.values()[0])
                .isArchived(archived)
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
