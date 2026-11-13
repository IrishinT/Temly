package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

/**
 * Проверки настроек пространства, которые ограничивают удаление и правку данных.
 * Используется сервисами проектов и записей времени.
 */
@Component
@RequiredArgsConstructor
public class WorkspaceLockPolicy {

    private final WorkspaceRepository workspaceRepository;

    /**
     * Проверяет, что в пространстве не запрещено удаление проектов
     */
    public void requireProjectDeletionAllowed(Long workspaceId) {
        if (findWorkspaceOrThrow(workspaceId).isPreventProjectDelete()) {
            throw new AccessDeniedException(
                    WORKSPACE_PROJECT_DELETE_PROHIBITED,
                    "Project deletion is prohibited in workspace id=" + workspaceId
            );
        }
    }

    /**
     * Проверяет, что в пространстве не запрещено удаление клиентов
     */
    public void requireClientDeletionAllowed(Long workspaceId) {
        if (findWorkspaceOrThrow(workspaceId).isPreventClientDelete()) {
            throw new AccessDeniedException(
                        WORKSPACE_CLIENT_DELETE_PROHIBITED,
                    "Client deletion is prohibited in workspace id=" + workspaceId
            );
        }
    }

    /**
     * Проверяет, что записи времени не старше срока блокировки пространства.
     * Пользователь с правом TIME_LOCK_OVERRIDE (OWNER и ADMIN) может менять записи в любом возрасте.
     */
    public void requireEntriesEditable(Long workspaceId, Collection<Instant> startTimes) {
        Integer lockDays = findWorkspaceOrThrow(workspaceId).getEditLockDays();
        if (lockDays == null || WorkspaceContextHolder.hasPermission(WorkspacePermission.TIME_LOCK_OVERRIDE)) {
            return;
        }

        Instant cutoff = Instant.now().minus(lockDays, ChronoUnit.DAYS);
        boolean hasLockedEntry = startTimes.stream().anyMatch(start -> start.isBefore(cutoff));
        if (hasLockedEntry) {
            throw new AccessDeniedException(
                    TIME_ENTRY_LOCKED,
                    "Time entry is older than the edit lock of workspace id=" + workspaceId
            );
        }
    }

    private WorkspaceEntity findWorkspaceOrThrow(Long workspaceId) {
        return workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        WORKSPACE_NOT_FOUND,
                        "Workspace id=" + workspaceId + " not found"
                ));
    }
}