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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет цепочку при лимите длины периода, равном 0: дашборд отвечает 400 до обращения к данным.
 * Членство в воркспейсе подменяется моком, чтобы не создавать записи в БД.
 */
@SpringBootTest(properties = "application.limits.max-report-range-days=0")
@AutoConfigureMockMvc
class ReportRangeLimitIntegrationTest {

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
    void shouldReturn400WhenReportRangeExceedsLimit() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard")
                        .with(user(new SecurityUser(1L, "user@example.com", "password", true)))
                        .header("X-Workspace-Id", "1")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ru")
                        .param("from", "2026-01-01T00:00:00Z")
                        .param("to", "2026-01-02T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REPORT_RANGE_TOO_LARGE"))
                .andExpect(jsonPath("$.message")
                        .value("Запрошенный период длиннее допустимого на этом сервере."));
    }
}
