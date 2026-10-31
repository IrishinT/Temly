package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет, что батч-операция с лимитом 0 отвечает 400 до обращения к записям.
 * Членство в воркспейсе подменяется моком, чтобы не создавать данные в БД.
 */
@SpringBootTest(properties = "application.limits.max-batch-size=0")
@AutoConfigureMockMvc
class BatchSizeLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WorkspaceMemberRepository workspaceMemberRepository;

    @BeforeEach
    void setUpMembership() {
        WorkspaceMemberEntity member = WorkspaceMemberEntity.builder()
                .workspace(WorkspaceEntity.builder().id(1L).isPersonal(true).build())
                .role(WorkspaceRole.OWNER)
                .build();
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(1L, 1L)).thenReturn(Optional.of(member));
    }

    @Test
    void shouldReturn400WhenBatchDeleteExceedsLimit() throws Exception {
        mockMvc.perform(post("/api/v1/timer/batch-delete")
                        .with(user(new SecurityUser(1L, "user@example.com", "password", true)))
                        .header("X-Workspace-Id", "1")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ru")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[1]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BATCH_TOO_LARGE"));
    }
}
