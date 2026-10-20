package com.gitlab.tirishin.temly.limits;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет всю цепочку при закрытой регистрации: настройка → LimitsService → AuthService → 403 с кодом.
 */
@SpringBootTest(properties = "application.limits.registration-enabled=false")
@AutoConfigureMockMvc
class RegistrationDisabledIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldExposeDisabledRegistrationInPublicConfig() throws Exception {
        mockMvc.perform(get("/api/v1/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationEnabled").value(false));
    }

    @Test
    void shouldReturn403WhenRegistrationIsDisabled() throws Exception {
        String body = """
                {"firstName":"Иван","lastName":"Петров","email":"user@example.com","password":"password1"}
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ru")
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REGISTRATION_DISABLED"))
                .andExpect(jsonPath("$.message").value("Регистрация на этом сервере отключена."));
    }
}
