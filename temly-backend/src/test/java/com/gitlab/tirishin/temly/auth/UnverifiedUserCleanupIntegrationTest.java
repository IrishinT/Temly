package com.gitlab.tirishin.temly.auth;

import com.gitlab.tirishin.temly.auth.service.AuthCleanupScheduler;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
@TestPropertySource(properties = "application.limits.unverified-user-retention-days=2")
class UnverifiedUserCleanupIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private WorkspaceRepository workspaceRepository;
    @Autowired
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Autowired
    private AuthCleanupScheduler authCleanupScheduler;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
    }

    @Test
    void cleanupUnverifiedUsers_removesOnlyStaleUnverifiedUsersAndTheirWorkspaces() {
        Instant now = Instant.now();

        Long staleUnverifiedUserId = createUser("stale@company.ru", false, now.minus(Duration.ofDays(3)));
        Long staleWorkspaceId = createPersonalWorkspace(staleUnverifiedUserId);

        Long freshUnverifiedUserId = createUser("fresh@company.ru", false, now.minus(Duration.ofDays(1)));
        Long freshWorkspaceId = createPersonalWorkspace(freshUnverifiedUserId);

        Long verifiedUserId = createUser("verified@company.ru", true, now.minus(Duration.ofDays(3)));
        Long verifiedWorkspaceId = createPersonalWorkspace(verifiedUserId);

        authCleanupScheduler.cleanupUnverifiedUsers();

        assertFalse(userRepository.existsById(staleUnverifiedUserId), "Старый неподтвержденный пользователь должен удалиться");
        assertFalse(workspaceRepository.existsById(staleWorkspaceId), "Личный воркспейс старого пользователя должен удалиться");

        assertTrue(userRepository.existsById(freshUnverifiedUserId), "Свежий неподтвержденный пользователь должен остаться");
        assertTrue(workspaceRepository.existsById(freshWorkspaceId), "Воркспейс свежего пользователя должен остаться");

        assertTrue(userRepository.existsById(verifiedUserId), "Подтвержденный пользователь должен остаться");
        assertTrue(workspaceRepository.existsById(verifiedWorkspaceId), "Воркспейс подтвержденного пользователя должен остаться");
    }

    private Long createUser(String email, boolean isVerified, Instant createdAt) {
        UserEntity user = userRepository.save(UserEntity.builder()
                .email(email)
                .passwordHash("secret_hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(isVerified)
                .createdAt(createdAt)
                .build());

        jdbc.update("UPDATE users SET created_at = ? WHERE id = ?",
                Timestamp.from(createdAt), user.getId());

        return user.getId();
    }

    private Long createPersonalWorkspace(Long userId) {
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Personal")
                .isPersonal(true)
                .build());

        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(userRepository.getReferenceById(userId))
                .role(WorkspaceRole.OWNER)
                .build());

        return workspace.getId();
    }
}