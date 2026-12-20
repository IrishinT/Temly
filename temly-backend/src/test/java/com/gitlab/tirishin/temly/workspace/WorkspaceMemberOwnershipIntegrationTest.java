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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class WorkspaceMemberOwnershipIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired WorkspaceRepository workspaces;
    @Autowired WorkspaceMemberRepository members;
    @Autowired JwtService jwt;

    private UserEntity owner;
    private UserEntity member;
    private WorkspaceEntity team;
    private WorkspaceEntity personal;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
        owner = user("owner@example.com");
        member = user("member@example.com");
        team = workspace("Team", false);
        personal = workspace("Personal", true);
        add(team, owner, WorkspaceRole.OWNER);
        add(team, member, WorkspaceRole.MEMBER);
        add(personal, owner, WorkspaceRole.OWNER);
    }

    @Test
    void ownershipTransferChangesRolesOnlyInSelectedTeamWorkspace() throws Exception {
        mvc.perform(post("/api/v1/members/{id}/transfer-ownership", member.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, team.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("OWNER"));

        assertThat(members.findByWorkspaceIdAndUserId(team.getId(), owner.getId()).orElseThrow().getRole()).isEqualTo(WorkspaceRole.ADMIN);
        assertThat(members.findByWorkspaceIdAndUserId(team.getId(), member.getId()).orElseThrow().getRole()).isEqualTo(WorkspaceRole.OWNER);
        assertThat(members.findByWorkspaceIdAndUserId(personal.getId(), owner.getId()).orElseThrow().getRole()).isEqualTo(WorkspaceRole.OWNER);
    }

    @Test
    void ownershipCannotBeTransferredInPersonalWorkspace() throws Exception {
        UserEntity personalMember = user("personal-member@example.com");
        add(personal, personalMember, WorkspaceRole.MEMBER);
        mvc.perform(post("/api/v1/members/{id}/transfer-ownership", personalMember.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, personal.getId()))
                .andExpect(status().isBadRequest());
        assertThat(members.findByWorkspaceIdAndUserId(personal.getId(), owner.getId()).orElseThrow().getRole()).isEqualTo(WorkspaceRole.OWNER);
    }

    @Test
    void memberCannotChangeRolesAndOwnerCannotBeRemoved() throws Exception {
        mvc.perform(patch("/api/v1/members/{id}/role", owner.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(member))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, team.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"MEMBER\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/members/{id}", owner.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(owner))
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, team.getId()))
                .andExpect(status().isBadRequest());
        assertThat(members.findByWorkspaceIdAndUserId(team.getId(), owner.getId()).orElseThrow().getRole()).isEqualTo(WorkspaceRole.OWNER);
    }

    private UserEntity user(String email) {
        return users.save(UserEntity.builder().email(email).passwordHash("hash").isVerified(true).build());
    }

    private WorkspaceEntity workspace(String name, boolean personal) {
        return workspaces.save(WorkspaceEntity.builder().name(name).isPersonal(personal).build());
    }

    private void add(WorkspaceEntity workspace, UserEntity user, WorkspaceRole role) {
        members.save(WorkspaceMemberEntity.builder().workspace(workspace).user(user).role(role).build());
    }

    private String token(UserEntity user) {
        return jwt.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }
}
