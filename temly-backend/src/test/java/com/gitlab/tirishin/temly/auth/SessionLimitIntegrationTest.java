package com.gitlab.tirishin.temly.auth;

import com.gitlab.tirishin.temly.auth.repo.RefreshTokenRepository;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@TestPropertySource(properties = "application.security.refresh-token.max-sessions-per-user=2")
class SessionLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long userId;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        UserEntity user = userRepository.save(UserEntity.builder()
                .email("user@company.ru")
                .passwordHash(passwordEncoder.encode("password1"))
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
        userId = user.getId();
    }

    @Test
    void loginsAboveLimit_keepOnlyNewestSessions() throws Exception {
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"user@company.ru\",\"password\":\"password1\"}"))
                    .andExpect(status().isOk());
        }

        assertEquals(2, refreshTokenRepository.findAllByUserIdOrderByCreatedAtDesc(userId).size());
    }
}
