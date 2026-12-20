package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.tag.TagService;
import com.gitlab.tirishin.temly.timer.dto.StartTimerRequest;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIMER_ALREADY_RUNNING;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIMER_NO_ACTIVE;

/**
 * Таймер пользователя: запуск, остановка и текущая запись.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class TimerService {

    private final TimeEntryRepository timeEntryRepository;
    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final TagService tagService;
    private final LimitsService limitsService;
    private final TimeEntryRules rules;
    private final TimeEntryAuditService auditService;
    private final WorkspaceActivityLogService activityLogService;

    @Transactional
    public TimeEntryResponse startTimer(Long userId, StartTimerRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        // Запуск и закрытие аккаунта синхронизируем по строке пользователя.
        UserEntity user = userRepository.lockActiveUser(userId);

        // Проверяем, нет ли уже запущенного таймера глобально
        if (timeEntryRepository.existsByUserIdAndEndTimeIsNull(userId)) {
            throw new DuplicateResourceException(
                    TIMER_ALREADY_RUNNING,
                    "User id=" + userId + " already has a running timer."
            );
        }

        rules.requireDailyEntriesLimit(userId, Instant.now());

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);
        ProjectEntity project = rules.resolveProject(workspaceId, request.projectId());
        Set<TagEntity> tags = tagService.resolveTags(workspaceId, request.tagIds());

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .workspace(workspaceProxy)
                .user(user)
                .project(project)
                .tags(tags)
                .description(request.description())
                .startTime(Instant.now())
                .endTime(null)
                .duration(null)
                .isManual(false)
                .build();

        TimeEntryEntity savedEntry = timeEntryRepository.save(entry);
        auditService.recordTimerStarted(savedEntry, userId);
        activityLogService.record(
                workspaceId, userId, WorkspaceActivityEventType.TIME_ENTRY_CREATED,
                WorkspaceActivitySubjectType.TIME_ENTRY, savedEntry.getId(), TimeEntryActivityDetails.snapshot(savedEntry)
        );
        return TimeEntryResponse.fromEntity(savedEntry);
    }

    @Transactional
    public TimeEntryResponse stopTimer(Long userId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);
        userRepository.lockActiveUser(userId);

        TimeEntryEntity activeEntry = timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .orElseThrow(() -> new BadRequestException(
                        TIMER_NO_ACTIVE,
                        "No active timer found to stop for user id=" + userId
                ));

        TimeEntryAuditService.Snapshot before = auditService.snapshot(activeEntry);
        finishEntry(activeEntry, Instant.now());
        TimeEntryEntity savedEntry = timeEntryRepository.save(activeEntry);
        auditService.recordTimerStopped(savedEntry, userId, before);
        return TimeEntryResponse.fromEntity(savedEntry);
    }

    @Transactional
    public void stopForAccountClosure(Long userId, Instant requestedAt) {
        timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .ifPresent(entry -> {
                    TimeEntryAuditService.Snapshot before = auditService.snapshot(entry);
                    finishEntry(entry, requestedAt);
                    auditService.recordTimerStopped(entry, userId, before);
                });
    }

    private void finishEntry(TimeEntryEntity activeEntry, Instant end) {
        rules.validateTimeInterval(activeEntry.getStartTime(), end);
        long durationInSecs = rules.calculateDurationInSeconds(activeEntry.getStartTime(), end);
        long maxSeconds = limitsService.getMaxEntryDurationSeconds();

        // Обрезка конца записи до максимальной длительности
        if (maxSeconds >= 0 && durationInSecs > maxSeconds) {
            log.warn("Timer for user id={} exceeded max entry duration: {}s cut to {}s",
                    activeEntry.getUser().getId(), durationInSecs, maxSeconds);
            end = activeEntry.getStartTime().plusSeconds(maxSeconds);
            durationInSecs = maxSeconds;
        }

        activeEntry.setEndTime(end);
        activeEntry.setDuration(durationInSecs);
        activeEntry.setIsManual(false);

    }

    public Optional<TimeEntryResponse> getCurrentTimer(Long userId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        return timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .map(TimeEntryResponse::fromEntity);
    }
}
