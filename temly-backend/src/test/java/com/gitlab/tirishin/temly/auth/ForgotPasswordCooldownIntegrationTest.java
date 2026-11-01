package com.gitlab.tirishin.temly.auth;

import com.gitlab.tirishin.temly.auth.entity.UserTokenEntity;
import com.gitlab.tirishin.temly.auth.repo.UserTokenRepository;
import com.gitlab.tirishin.temly.mail.SMTPService;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ForgotPasswordCooldownIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserTokenRepository userTokenRepository;

    @MockitoBean
    private SMTPService smtpService;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        userRepository.save(UserEntity.builder()
                .email("user@company.ru")
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
    }

    @Test
    void requestInsideCooldown_keepsFirstLinkAndCreatesNoNewToken() throws Exception {
        requestReset().andExpect(status().isOk())
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());
        List<UserTokenEntity> afterFirst = userTokenRepository.findAll();
        assertEquals(1, afterFirst.size());
        String firstHash = afterFirst.get(0).getTokenHash();

        requestReset().andExpect(status().isOk())
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());

        List<UserTokenEntity> afterSecond = userTokenRepository.findAll();
        assertEquals(1, afterSecond.size());
        assertEquals(firstHash, afterSecond.get(0).getTokenHash());
        assertTrue(afterSecond.get(0).getExpiresAt().isAfter(Instant.now()));
    }

    private ResultActions requestReset() throws Exception {
        return mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"user@company.ru\"}"));
    }
}
