package com.gitlab.tirishin.temly.limits;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет всю цепочку при исчерпанном лимите пользователей. Лимит 0 не требует подсчёта в БД,
 * поэтому тест не зависит от того, сколько пользователей уже есть в базе.
 */
@SpringBootTest(properties = "application.limits.max-users=0")
@AutoConfigureMockMvc
class UserLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn403WhenUserLimitIsReached() throws Exception {
        String body = """
                {"firstName":"Иван","lastName":"Петров","email":"user@example.com","password":"password1"}
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ru")
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("USER_LIMIT_REACHED"))
                .andExpect(jsonPath("$.message")
                        .value("Достигнуто максимальное число пользователей на этом сервере."));
    }
}
