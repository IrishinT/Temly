package com.gitlab.tirishin.temly.workspace;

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

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.USER_NOT_FOUND;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.USER_NOT_VERIFIED;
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
    void addMember_rejectsUnverifiedUser() throws Exception {
        mockMvc.perform(post("/api/v1/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, teamWorkspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "pending@company.ru",
                                  "role": "MEMBER"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(USER_NOT_FOUND));
    }
}