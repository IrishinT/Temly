package com.gitlab.tirishin.temly.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет, что запрос без действующей аутентификации получает 401 с телом ошибки,
 * а не 403 без тела: по 401 клиент обновляет access-токен через /auth/refresh.
 */
@SpringBootTest
@AutoConfigureMockMvc
class JwtAuthenticationEntryPointTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn401WithErrorBodyWhenTokenIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/timer/stop"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("JWT_INVALID"))
                .andExpect(jsonPath("$.path").value("/api/v1/timer/stop"));
    }

    @Test
    void shouldReturn401WhenTokenIsInvalidOrExpired() throws Exception {
        mockMvc.perform(get("/api/v1/timer/get")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.or.expired"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("JWT_INVALID"));
    }

    @Test
    void shouldLocalizeMessageByAcceptLanguage() throws Exception {
        mockMvc.perform(post("/api/v1/timer/stop")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ru"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Недействительный или просроченный токен авторизации."));

        mockMvc.perform(post("/api/v1/timer/stop")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired JWT token."));
    }

    @Test
    void shouldKeepRefreshWithoutCookieAsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TOKEN_INVALID"));
    }
}
