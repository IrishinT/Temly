package com.gitlab.tirishin.temly.auth;

import com.gitlab.tirishin.temly.mail.SMTPService;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TOO_MANY_LOGIN_ATTEMPTS;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.USER_NOT_VERIFIED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TOO_MANY_REQUESTS;
import java.util.Locale;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Сквозные сценарии входа и повторной отправки письма с реальной БД. Письма подменяются моком:
 * проверяем только факт отправки, содержимое письма не важно.
 */
@IntegrationTest
class AuthIntegrationTest {

    private static final String PASSWORD = "password1";
    private static final String EMAIL = "owner@company.ru";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private SMTPService smtpService;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
    }

    @Test
    void login_locksAccountAfterFailedAttemptsEvenForCorrectPassword() throws Exception {
        createUser(EMAIL, true);

        for (int i = 0; i < 5; i++) {
            login(EMAIL, "wrong-password").andExpect(status().isUnauthorized());
        }

        login(EMAIL, PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(TOO_MANY_LOGIN_ATTEMPTS))
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));
    }

    @Test
    void login_rejectsUnverifiedUserEvenWithCorrectPassword() throws Exception {
        createUser(EMAIL, false);

        login(EMAIL, PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(USER_NOT_VERIFIED));
    }

    @Test
    void login_returnsTokenForVerifiedUserWithCorrectPassword() throws Exception {
        UserEntity user = createUser(EMAIL, true);

        login(EMAIL, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.userId").value(user.getId()))
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    void resendVerification_neverRevealsAccountAndRespectsCooldown() throws Exception {
        createUser("verified@company.ru", true);
        UserEntity uNotVerified = createUser("pending@company.ru", false);

        // Неизвестный и уже подтверждённый адрес: тот же ответ, письмо не уходит
        resend("nobody@company.ru")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retryAfterSeconds").value(30));
        resend("verified@company.ru")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retryAfterSeconds").value(30));

        verify(smtpService, never()).sendVerificationEmail(any(), anyString(), any(Locale.class));

        // Неподтверждённый адрес получает письмо, повтор сразу после этого — отказ по кулдауну
        resend("pending@company.ru")
                .andExpect(status().isOk());
        verify(smtpService, times(1)).sendVerificationEmail(
                argThat(user -> user != null && uNotVerified.getId().equals(user.getId())),
                anyString(),
                any(Locale.class)
        );

        resend("pending@company.ru")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(TOO_MANY_REQUESTS));
        verify(smtpService, times(1)).sendVerificationEmail(any(), anyString(), any(Locale.class));
    }

    private UserEntity createUser(String email, boolean verified) {
        return userRepository.save(UserEntity.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(PASSWORD))
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(verified)
                .build());
    }

    private org.springframework.test.web.servlet.ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    private org.springframework.test.web.servlet.ResultActions resend(String email) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/resend-verification")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\"}".formatted(email)));
    }
}
