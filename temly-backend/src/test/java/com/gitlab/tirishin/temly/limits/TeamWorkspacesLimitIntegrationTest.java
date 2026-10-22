package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.security.SecurityUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет всю цепочку при лимите рабочих пространств на сервере, равном 0. Лимит 0 не требует подсчёта в БД,
 * поэтому тест не зависит от того, какие воркспейсы уже есть в базе.
 */
@SpringBootTest(properties = "application.limits.max-team-workspaces=0")
@AutoConfigureMockMvc
class TeamWorkspacesLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn403WhenServerTeamWorkspaceLimitIsReached() throws Exception {
        String body = """
                {"name":"Agency"}
                """;

        mockMvc.perform(post("/api/v1/workspaces")
                        .with(user(new SecurityUser(1L, "user@example.com", "password", true)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ru")
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TEAM_WORKSPACE_LIMIT_REACHED"))
                .andExpect(jsonPath("$.message")
                        .value("На этом сервере достигнуто максимальное число рабочих пространств."));
    }
}
