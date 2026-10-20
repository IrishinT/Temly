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
 * Проверяет всю цепочку при ограничении доменов: настройка → LimitsService → AuthService → 403 с кодом.
 */
@SpringBootTest(properties = "application.limits.registration-allowed-domains=company.ru, Partner.com")
@AutoConfigureMockMvc
class RegistrationDomainIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldExposeNormalizedAllowedDomainsInPublicConfig() throws Exception {
        mockMvc.perform(get("/api/v1/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationAllowedDomains[0]").value("company.ru"))
                .andExpect(jsonPath("$.registrationAllowedDomains[1]").value("partner.com"))
                .andExpect(jsonPath("$.registrationAllowedDomains.length()").value(2));
    }

    @Test
    void shouldReturn403WhenEmailDomainIsNotInAllowedList() throws Exception {
        String body = """
                {"firstName":"Иван","lastName":"Петров","email":"User@Example.com","password":"password1"}
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ru")
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REGISTRATION_DOMAIN_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message")
                        .value("Регистрация с почтой этого домена на этом сервере не разрешена."));
    }
}
