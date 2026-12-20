package com.gitlab.tirishin.temly.tag;

import com.gitlab.tirishin.temly.common.PaletteColor;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TAGS_LIMIT_REACHED;

@IntegrationTest
@TestPropertySource(properties = "application.limits.max-tags-per-workspace=3")
class TagIsolationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired WorkspaceRepository workspaces;
    @Autowired WorkspaceMemberRepository members;
    @Autowired TagRepository tags;
    @Autowired JwtService jwt;

    private UserEntity user;
    private WorkspaceEntity first;
    private WorkspaceEntity second;
    private String token;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
        user = users.save(UserEntity.builder().email("tags@example.com").passwordHash("hash").isVerified(true).build());
        first = workspace("First");
        second = workspace("Second");
        members.save(WorkspaceMemberEntity.builder().workspace(first).user(user).role(WorkspaceRole.OWNER).build());
        members.save(WorkspaceMemberEntity.builder().workspace(second).user(user).role(WorkspaceRole.OWNER).build());
        token = jwt.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }

    @Test
    void tagCrudIsScopedToSelectedWorkspace() throws Exception {
        var foreign = tags.save(TagEntity.builder().workspace(second).name("Private").color(PaletteColor.COLOR_01).build());
        var existing = tags.save(TagEntity.builder().workspace(first).name("Existing").color(PaletteColor.COLOR_01).build());
        String auth = "Bearer " + token;
        mvc.perform(post("/api/v1/tags").header(HttpHeaders.AUTHORIZATION, auth)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId())
                        .contentType(MediaType.APPLICATION_JSON) .content("""
                                {"name":"  Focus  ","color":"COLOR_02"}
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Focus"));
        mvc.perform(get("/api/v1/tags").header(HttpHeaders.AUTHORIZATION, auth)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Existing"))
                .andExpect(jsonPath("$[1].name").value("Focus"));
        mvc.perform(post("/api/v1/tags").header(HttpHeaders.AUTHORIZATION, auth)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"focus\",\"color\":\"COLOR_03\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/tags/{id}", existing.getId()).header(HttpHeaders.AUTHORIZATION, auth)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\",\"color\":\"COLOR_04\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Renamed"));
        mvc.perform(get("/api/v1/tags/" + foreign.getId()).header(HttpHeaders.AUTHORIZATION, auth)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId()))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/tags/" + foreign.getId()).header(HttpHeaders.AUTHORIZATION, auth)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId()))
                .andExpect(status().isNotFound());
        org.assertj.core.api.Assertions.assertThat(tags.findById(foreign.getId())).isPresent();
    }

    @Test
    void tagCreationStopsAtWorkspaceLimit() throws Exception {
        String auth = "Bearer " + token;
        for (String name : java.util.List.of("One", "Two", "Three")) {
            mvc.perform(post("/api/v1/tags").header(HttpHeaders.AUTHORIZATION, auth)
                            .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"" + name + "\",\"color\":\"COLOR_01\"}"))
                    .andExpect(status().isCreated());
        }
        mvc.perform(post("/api/v1/tags").header(HttpHeaders.AUTHORIZATION, auth)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Four\",\"color\":\"COLOR_01\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(TAGS_LIMIT_REACHED));
        org.assertj.core.api.Assertions.assertThat(tags.findAllByWorkspaceIdOrderByNameAsc(first.getId())).hasSize(3);
    }

    private WorkspaceEntity workspace(String name) {
        return workspaces.save(WorkspaceEntity.builder().name(name).isPersonal(false).build());
    }
}
