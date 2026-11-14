package com.gitlab.tirishin.temly.auth.service;

import com.gitlab.tirishin.temly.auth.repo.RefreshTokenRepository;
import com.gitlab.tirishin.temly.auth.repo.UserTokenRepository;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceInvitationRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class AuthCleanupScheduler {

    private final UserTokenRepository userTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginAttemptService loginAttemptService;
    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceInvitationRepository workspaceInvitationRepository;
    private final LimitsProperties limits;

    /**
     * Очистка устаревших токенов и записей о неудачных входах в 03:00
     */
    @Scheduled(cron = "0 0 3 * * ?")
    @Transactional
    public void cleanupExpiredTokens() {
        Instant now = Instant.now();
        log.info("Starting scheduled cleanup of expired tokens...");

        userTokenRepository.deleteAllExpiredSince(now);
        refreshTokenRepository.deleteAllExpiredSince(now);
        loginAttemptService.cleanupStale();

        Instant staleCutoff = now.minus(Duration.ofDays(30));
        workspaceInvitationRepository.deleteAllStaleBefore(staleCutoff);

        log.info("Expired tokens cleanup completed.");
    }

    /**
     * Очистка неподтверждённых аккаунтов старше установленного срока в 03:30
     */
    @Scheduled(cron = "0 30 3 * * ?")
    @Transactional
    public void cleanupUnverifiedUsers() {
        long retentionDays = limits.unverifiedUserRetentionDays();
        if (retentionDays <= 0) {
            return;
        }

        Instant cutoff = Instant.now().minus(Duration.ofDays(retentionDays));
        List<Long> staleUserIds = userRepository.findUnverifiedUserIdsCreatedBefore(cutoff);

        if (staleUserIds.isEmpty()) {
            return;
        }

        log.info("Starting cleanup of {} stale unverified users created before {}", staleUserIds.size(), cutoff);

        // Удаляем личные пространства пользователей (предотвращает появление осиротевших записей в workspaces)
        workspaceRepository.deletePersonalWorkspacesByUserIds(staleUserIds);

        // Удаляем пользователей (БД каскадно удалит токены и записи workspace_members)
        userRepository.deleteAllByIdIn(staleUserIds);

        log.info("Stale unverified users cleanup completed. Successfully removed {} accounts.", staleUserIds.size());
    }

}