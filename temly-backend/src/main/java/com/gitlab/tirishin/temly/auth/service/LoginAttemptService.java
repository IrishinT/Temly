package com.gitlab.tirishin.temly.auth.service;

import com.gitlab.tirishin.temly.auth.entity.LoginAttemptEntity;
import com.gitlab.tirishin.temly.auth.repo.LoginAttemptRepository;
import com.gitlab.tirishin.temly.common.exception.RateLimitException;
import com.gitlab.tirishin.temly.common.utils.DataMaskingUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TOO_MANY_LOGIN_ATTEMPTS;

/**
 * Блокировка входа по email после серии неудачных попыток.
 * Счетчик хранится в БД по нормализованному email независимо от того, существует ли аккаунт,
 * поэтому ответ о блокировке не позволяет перечислять пользователей.
 * Методы вызываются вне транзакции входа, чтобы ее откат не затирал счетчик.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // TODO: Рассмотреть явное объявление транзакций на уровне методов.
public class LoginAttemptService {

    private final LoginAttemptRepository loginAttemptRepository;

    // TODO: Перейти на внедрение конфигурации через конструктор.
    @Value("${application.security.login-lock.max-attempts:5}")
    private int maxAttempts;

    @Value("${application.security.login-lock.base-seconds:60}")
    private long baseSeconds;

    @Value("${application.security.login-lock.max-seconds:900}")
    private long maxSeconds;

    @Value("${application.security.login-lock.reset-window-minutes:30}")
    private long resetWindowMinutes;

    /**
     * Проверка блокировки: пока она активна, вход отклоняется даже с верным паролем
     */

    // TODO: Ограничить параллельные попытки входа, поскольку проверка блокировки и учёт неудачи не атомарны.
    public void checkNotLocked(String email) {
        loginAttemptRepository.findById(email)
                .map(LoginAttemptEntity::getLockedUntil)
                .filter(lockedUntil -> lockedUntil != null && lockedUntil.isAfter(Instant.now()))
                .ifPresent(lockedUntil -> {
                    long remainingSeconds = Math.max(1,
                            (Duration.between(Instant.now(), lockedUntil).toMillis() + 999) / 1000);
                    throw new RateLimitException(
                            TOO_MANY_LOGIN_ATTEMPTS,
                            remainingSeconds,
                            "Login locked for email: " + DataMaskingUtils.maskEmail(email) + ". Retry after " + remainingSeconds + " seconds"
                    );
                });
    }

    /**
     * Учет неудачного входа. После maxAttempts неудач включается блокировка с экспоненциальным ростом
     */
    @Transactional
    public void recordFailure(String email) {
        Instant now = Instant.now();

        // Строка блокируется на запись: параллельные неудачные входы учитываются по очереди
        loginAttemptRepository.insertIfAbsent(email, now);
        LoginAttemptEntity attempt = loginAttemptRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new IllegalStateException("Login attempt row not found for email: " + DataMaskingUtils.maskEmail(email)));

        // Давние неудачи без активной блокировки не копятся: счетчик начинается заново
        boolean lockExpired = attempt.getLockedUntil() == null || attempt.getLockedUntil().isBefore(now);
        boolean windowPassed = attempt.getLastFailedAt().isBefore(now.minus(resetWindowMinutes, ChronoUnit.MINUTES));
        if (lockExpired && windowPassed) {
            attempt.setFailedCount(0);
            attempt.setLockedUntil(null);
        }

        attempt.setFailedCount(attempt.getFailedCount() + 1);
        attempt.setLastFailedAt(now);

        if (attempt.getFailedCount() >= maxAttempts) {
            attempt.setLockedUntil(now.plusSeconds(calculateLockSeconds(attempt.getFailedCount())));
        }

        loginAttemptRepository.save(attempt);
    }

    /**
     * Сброс счетчика после успешного входа
     */
    @Transactional
    public void reset(String email) {
        loginAttemptRepository.deleteByEmail(email);
    }

    /**
     * Удаление устаревших записей (вызывается ночной очисткой)
     */
    @Transactional
    public void cleanupStale() {
        Instant now = Instant.now();
        loginAttemptRepository.deleteAllStale(now.minus(resetWindowMinutes, ChronoUnit.MINUTES), now);
    }

    /**
     * Расчет длительности блокировки:
     * lock = min(maxSeconds, baseSeconds * 2^(failedCount - maxAttempts))
     */
    long calculateLockSeconds(int failedCount) {
        int exponent = Math.min(Math.max(failedCount - maxAttempts, 0), 30);
        return Math.min(maxSeconds, baseSeconds * (1L << exponent));
    }
}
