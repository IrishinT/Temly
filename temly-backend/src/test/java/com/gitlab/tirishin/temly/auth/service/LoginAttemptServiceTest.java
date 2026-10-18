package com.gitlab.tirishin.temly.auth.service;

import com.gitlab.tirishin.temly.auth.entity.LoginAttemptEntity;
import com.gitlab.tirishin.temly.auth.repo.LoginAttemptRepository;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import com.gitlab.tirishin.temly.common.exception.RateLimitException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private LoginAttemptRepository loginAttemptRepository;

    @InjectMocks
    private LoginAttemptService loginAttemptService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(loginAttemptService, "maxAttempts", 5);
        ReflectionTestUtils.setField(loginAttemptService, "baseSeconds", 60L);
        ReflectionTestUtils.setField(loginAttemptService, "maxSeconds", 900L);
        ReflectionTestUtils.setField(loginAttemptService, "resetWindowMinutes", 30L);
    }

    private LoginAttemptEntity attempt(int failedCount, Instant lastFailedAt, Instant lockedUntil) {
        return LoginAttemptEntity.builder()
                .email(EMAIL)
                .failedCount(failedCount)
                .lastFailedAt(lastFailedAt)
                .lockedUntil(lockedUntil)
                .build();
    }

    @Test
    void checkNotLocked_withoutRecord_passes() {
        when(loginAttemptRepository.findById(EMAIL)).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> loginAttemptService.checkNotLocked(EMAIL));
    }

    @Test
    void checkNotLocked_withExpiredLock_passes() {
        when(loginAttemptRepository.findById(EMAIL)).thenReturn(Optional.of(
                attempt(5, Instant.now().minusSeconds(120), Instant.now().minusSeconds(10))));

        assertDoesNotThrow(() -> loginAttemptService.checkNotLocked(EMAIL));
    }

    @Test
    void checkNotLocked_withActiveLock_throwsRateLimitWithRemainingTime() {
        when(loginAttemptRepository.findById(EMAIL)).thenReturn(Optional.of(
                attempt(5, Instant.now(), Instant.now().plusSeconds(60))));

        RateLimitException ex = assertThrows(RateLimitException.class,
                () -> loginAttemptService.checkNotLocked(EMAIL));

        assertEquals(ErrorCode.TOO_MANY_LOGIN_ATTEMPTS, ex.getErrorCode());
        assertTrue(ex.getRetryAfterSeconds() > 0 && ex.getRetryAfterSeconds() <= 60);
    }

    @Test
    void recordFailure_belowLimit_doesNotLock() {
        LoginAttemptEntity entity = attempt(3, Instant.now().minusSeconds(5), null);
        when(loginAttemptRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(entity));

        loginAttemptService.recordFailure(EMAIL);

        assertEquals(4, entity.getFailedCount());
        assertNull(entity.getLockedUntil());
        verify(loginAttemptRepository).save(entity);
    }

    @Test
    void recordFailure_reachingLimit_locksForBaseSeconds() {
        LoginAttemptEntity entity = attempt(4, Instant.now().minusSeconds(5), null);
        when(loginAttemptRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(entity));

        loginAttemptService.recordFailure(EMAIL);

        assertEquals(5, entity.getFailedCount());
        assertNotNull(entity.getLockedUntil());
        long lockSeconds = Duration.between(Instant.now(), entity.getLockedUntil()).toSeconds();
        assertTrue(lockSeconds > 55 && lockSeconds <= 60);
    }

    @Test
    void recordFailure_afterLockExpired_doublesLock() {
        LoginAttemptEntity entity = attempt(5, Instant.now().minusSeconds(70), Instant.now().minusSeconds(10));
        when(loginAttemptRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(entity));

        loginAttemptService.recordFailure(EMAIL);

        assertEquals(6, entity.getFailedCount());
        long lockSeconds = Duration.between(Instant.now(), entity.getLockedUntil()).toSeconds();
        assertTrue(lockSeconds > 115 && lockSeconds <= 120);
    }

    @Test
    void recordFailure_afterQuietWindow_startsCounterOver() {
        // Прошло больше 30 минут с последней неудачи, блокировки нет
        LoginAttemptEntity entity = attempt(4, Instant.now().minus(Duration.ofMinutes(40)), null);
        when(loginAttemptRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(entity));

        loginAttemptService.recordFailure(EMAIL);

        assertEquals(1, entity.getFailedCount());
        assertNull(entity.getLockedUntil());
    }

    @Test
    void recordFailure_createsRowIfAbsentBeforeLocking() {
        when(loginAttemptRepository.findByEmailForUpdate(EMAIL))
                .thenReturn(Optional.of(attempt(0, Instant.now(), null)));

        loginAttemptService.recordFailure(EMAIL);

        verify(loginAttemptRepository).insertIfAbsent(eq(EMAIL), any(Instant.class));
    }

    @Test
    void calculateLockSeconds_growsExponentiallyAndIsCapped() {
        assertEquals(60L, loginAttemptService.calculateLockSeconds(5));
        assertEquals(120L, loginAttemptService.calculateLockSeconds(6));
        assertEquals(240L, loginAttemptService.calculateLockSeconds(7));
        assertEquals(480L, loginAttemptService.calculateLockSeconds(8));
        assertEquals(900L, loginAttemptService.calculateLockSeconds(9));
        assertEquals(900L, loginAttemptService.calculateLockSeconds(1000));
    }

    @Test
    void reset_deletesRecord() {
        loginAttemptService.reset(EMAIL);

        verify(loginAttemptRepository).deleteByEmail(EMAIL);
    }

    @Test
    void cleanupStale_deletesOldRecords() {
        loginAttemptService.cleanupStale();

        verify(loginAttemptRepository).deleteAllStale(any(Instant.class), any(Instant.class));
    }
}
