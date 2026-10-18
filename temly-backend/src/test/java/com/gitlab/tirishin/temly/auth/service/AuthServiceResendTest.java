package com.gitlab.tirishin.temly.auth.service;

import com.gitlab.tirishin.temly.auth.dto.ResendVerificationRequest;
import com.gitlab.tirishin.temly.auth.dto.ResendVerificationResponse;
import com.gitlab.tirishin.temly.auth.repo.UserTokenRepository;
import com.gitlab.tirishin.temly.common.exception.RateLimitException;
import com.gitlab.tirishin.temly.mail.SMTPService;
import com.gitlab.tirishin.temly.security.TokenService;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceResendTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserTokenRepository userTokenRepository;
    @Mock
    private TokenService tokenService;
    @Mock
    private SMTPService emailService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "cooldownBaseSeconds", 30L);
        ReflectionTestUtils.setField(authService, "cooldownMaxSeconds", 300L);
        ReflectionTestUtils.setField(authService, "cooldownWindowMinutes", 60L);
        ReflectionTestUtils.setField(authService, "emailVerificationTtlHours", 24L);
    }

    private ResendVerificationRequest request() {
        return new ResendVerificationRequest(EMAIL);
    }

    private UserEntity user(boolean verified) {
        UserEntity user = UserEntity.builder().id(1L).email(EMAIL).passwordHash("hash").build();
        user.setVerified(verified);
        return user;
    }

    @Test
    void unknownEmail_returnsBaseCooldown_andSendsNothing() {
        when(userRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.empty());

        ResendVerificationResponse response = authService.resendVerification(request());

        assertEquals(30L, response.retryAfterSeconds());
        verifyNoInteractions(tokenService, emailService);
        verify(userTokenRepository, never()).save(any());
    }

    @Test
    void verifiedUser_returnsBaseCooldown_andSendsNothing() {
        when(userRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(user(true)));

        ResendVerificationResponse response = authService.resendVerification(request());

        assertEquals(30L, response.retryAfterSeconds());
        verifyNoInteractions(tokenService, emailService);
        verify(userTokenRepository, never()).save(any());
    }

    @Test
    void unverifiedUserWithoutTokens_sendsEmail_andReturnsNextCooldown() {
        when(userRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(user(false)));
        when(userTokenRepository.countByUserIdAndTypeAndCreatedAtAfter(any(), any(), any())).thenReturn(0L);
        when(userTokenRepository.findLatestCreatedAtByUserIdAndType(any(), any())).thenReturn(Optional.empty());
        when(tokenService.generateTokenPair()).thenReturn(new TokenService.TokenPair("raw", "hash"));

        ResendVerificationResponse response = authService.resendVerification(request());

        assertEquals(30L, response.retryAfterSeconds());
        verify(userTokenRepository).save(any());
        verify(emailService).sendVerificationEmail(EMAIL, "", "raw");
    }

    @Test
    void unverifiedUserWithinCooldown_throwsRateLimit_andSendsNothing() {
        when(userRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(user(false)));
        when(userTokenRepository.countByUserIdAndTypeAndCreatedAtAfter(any(), any(), any())).thenReturn(1L);
        when(userTokenRepository.findLatestCreatedAtByUserIdAndType(any(), any()))
                .thenReturn(Optional.of(Instant.now().minusSeconds(10)));

        RateLimitException ex = assertThrows(RateLimitException.class,
                () -> authService.resendVerification(request()));

        // Кулдаун 30 с, прошло около 10 с
        assertTrue(ex.getRetryAfterSeconds() > 0 && ex.getRetryAfterSeconds() <= 20);
        verifyNoInteractions(tokenService, emailService);
        verify(userTokenRepository, never()).save(any());
    }
}
