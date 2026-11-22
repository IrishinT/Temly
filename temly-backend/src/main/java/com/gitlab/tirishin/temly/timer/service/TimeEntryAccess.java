package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ACCESS_DENIED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIME_ENTRY_NOT_FOUND;

/**
 * Доступ к чужим и своим записям времени: владелец, право TIME_ENTRIES_MANAGE_ALL и аудит правок.
 */
@Component
@RequiredArgsConstructor
public class TimeEntryAccess {

    private final TimeEntryRepository timeEntryRepository;
    private final UserRepository userRepository;

    /**
     * Запись в пространстве, доступная текущему пользователю: своя, либо чужая при праве TIME_ENTRIES_MANAGE_ALL
     */
    public TimeEntryEntity findEntryOrThrow(Long workspaceId, Long userId, Long entryId) {
        TimeEntryEntity entry = timeEntryRepository.findByIdAndWorkspaceId(entryId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        TIME_ENTRY_NOT_FOUND,
                        String.format("Time entry id=%d not found in workspace id=%d", entryId, workspaceId)
                ));

        if (!entry.getUser().getId().equals(userId)) {
            if (!WorkspaceContextHolder.hasPermission(WorkspacePermission.TIME_ENTRIES_MANAGE_ALL)) {
                throw new AccessDeniedException(ACCESS_DENIED, "You do not have permission to modify this time entry");
            }
            requireFinishedIfForeign(entry, userId);
        }

        return entry;
    }

    /**
     * Записи для пакетной операции: свои, а при праве TIME_ENTRIES_MANAGE_ALL — записи любых участников пространства
     */
    public List<TimeEntryEntity> findEntriesForBatch(Long workspaceId, Long userId, Set<Long> ids) {
        if (!WorkspaceContextHolder.hasPermission(WorkspacePermission.TIME_ENTRIES_MANAGE_ALL)) {
            return timeEntryRepository.findAllByWorkspaceIdAndUserIdAndIdIn(workspaceId, userId, ids);
        }

        List<TimeEntryEntity> entries = timeEntryRepository.findAllByWorkspaceIdAndIdIn(workspaceId, ids);
        entries.forEach(entry -> requireFinishedIfForeign(entry, userId));
        return entries;
    }

    /**
     * Фиксирует аудит последней правки: кто и когда менял запись
     */
    public void markUpdated(TimeEntryEntity entry, Long userId) {
        entry.setUpdatedBy(userRepository.getReferenceById(userId));
        entry.setUpdatedAt(Instant.now());
    }

    /**
     * Запущенный таймер чужого участника не правим и не удаляем: он идёт прямо сейчас
     */
    private static void requireFinishedIfForeign(TimeEntryEntity entry, Long userId) {
        if (entry.getEndTime() == null && !entry.getUser().getId().equals(userId)) {
            throw new AccessDeniedException(ACCESS_DENIED, "Running time entry of another user cannot be modified");
        }
    }
}
