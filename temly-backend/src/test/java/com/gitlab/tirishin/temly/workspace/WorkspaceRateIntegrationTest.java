package com.gitlab.tirishin.temly.workspace;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ACCESS_DENIED;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class WorkspaceRateIntegrationTest {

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

    private WorkspaceEntity workspace;
    private ClientEntity client;
    private UserEntity owner;
    private UserEntity admin;
    private UserEntity manager;
    private UserEntity member;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Команда")
                .isPersonal(false)
                .hourlyRate(new BigDecimal("1500.00"))
                .build());

        client = clientRepository.save(ClientEntity.builder()
                .workspace(workspace)
                .name("Клиент")
                .color(PaletteColor.values()[0])
                .hourlyRate(new BigDecimal("900.00"))
                .build());

        owner = saveUser("owner@company.ru");
        admin = saveUser("admin@company.ru");
        manager = saveUser("manager@company.ru");
        member = saveUser("member@company.ru");
        saveMembership(owner, WorkspaceRole.OWNER);
        saveMembership(admin, WorkspaceRole.ADMIN);
        saveMembership(manager, WorkspaceRole.MANAGER);
        saveMembership(member, WorkspaceRole.MEMBER);
    }

    @Test
    void getSettings_memberDoesNotSeeWorkspaceRate() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces/{id}/settings", workspace.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hourlyRate").value(nullValue()));
    }

    @Test
    void getSettings_adminSeesWorkspaceRate() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces/{id}/settings", workspace.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hourlyRate").value(1500.0));
    }

    @Test
    void getClient_managerSeesClientRate_memberDoesNot() throws Exception {
        mockMvc.perform(get("/api/v1/clients/{id}", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(manager))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hourlyRate").value(900.0));

        mockMvc.perform(get("/api/v1/clients/{id}", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(member))
                        .header(WORKSPACE_HEADER, workspace.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hourlyRate").value(nullValue()));
    }

    @Test
    void updateClient_managerChangesRate_isForbidden() throws Exception {
        mockMvc.perform(put("/api/v1/clients/{id}", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(manager))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(clientJson("1200.00")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ACCESS_DENIED));
    }

    @Test
    void updateClient_managerKeepsRate_isAllowed() throws Exception {
        mockMvc.perform(put("/api/v1/clients/{id}", client.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(manager))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(clientJson("900")))
                .andExpect(status().isOk());
    }

    private String clientJson(String rate) {
        return """
                {"name": "Клиент", "color": "%s", "notes": null, "hourlyRate": %s}
                """.formatted(PaletteColor.values()[0].name(), rate);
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