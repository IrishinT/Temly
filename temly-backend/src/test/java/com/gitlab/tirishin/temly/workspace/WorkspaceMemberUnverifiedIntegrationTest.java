package com.gitlab.tirishin.temly.workspace;

import com.gitlab.tirishin.temly.mail.SMTPService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Locale;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.USER_NOT_VERIFIED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class WorkspaceMemberUnverifiedIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private WorkspaceRepository workspaceRepository;
    @Autowired
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private SMTPService smtpService;

    private String ownerToken;
    private Long teamWorkspaceId;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        UserEntity owner = userRepository.save(UserEntity.builder()
                .email("owner@company.ru")
                .passwordHash("hash")
                .firstName("Олег")
                .lastName("Владельцев")
                .isVerified(true)
                .build());

        WorkspaceEntity teamWorkspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Team Space")
                .isPersonal(false)
                .build());

        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(teamWorkspace)
                .user(owner)
                .role(WorkspaceRole.OWNER)
                .build());

        teamWorkspaceId = teamWorkspace.getId();
        ownerToken = jwtService.generateToken(owner.getId(), owner.getEmail(), owner.getTokenVersion());

        userRepository.save(UserEntity.builder()
                .email("pending@company.ru")
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Ждущий")
                .isVerified(false)
                .build());
    }

    @Test
    void createInvitation_forUnverifiedUser_createsPendingInviteWithoutEmail() throws Exception {
        mockMvc.perform(post("/api/v1/invitations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, teamWorkspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "pending@company.ru"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("pending@company.ru"));

        Integer pending = jdbc.queryForObject(
                "SELECT COUNT(*) FROM workspace_invitations WHERE email = ? AND status = 'PENDING'",
                Integer.class, "pending@company.ru");
        assertEquals(1, pending);

        verify(smtpService, never()).sendWorkspaceInviteEmail(any(), any(), any(), anyString(), any(Locale.class));
    }

    @Test
    void acceptInvitation_byUnverifiedUser_isForbidden() throws Exception {
        String createResponse = mockMvc.perform(post("/api/v1/invitations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, teamWorkspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "pending@company.ru"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String rawToken = createResponse.replaceAll(".*token=([^\"]+)\".*", "$1");

        UserEntity pending = userRepository.findByEmail("pending@company.ru").orElseThrow();
        String pendingToken = jwtService.generateToken(pending.getId(), pending.getEmail(), pending.getTokenVersion());

        mockMvc.perform(post("/api/v1/invitations/accept")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pendingToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\": \"" + rawToken + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(USER_NOT_VERIFIED));
    }
}
