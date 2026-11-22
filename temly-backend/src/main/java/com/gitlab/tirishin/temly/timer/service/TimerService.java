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
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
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

    @Transactional
    public TimeEntryResponse startTimer(Long userId, StartTimerRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        // Проверяем, нет ли уже запущенного таймера глобально
        if (timeEntryRepository.existsByUserIdAndEndTimeIsNull(userId)) {
            throw new DuplicateResourceException(
                    TIMER_ALREADY_RUNNING,
                    "User id=" + userId + " already has a running timer."
            );
        }

        rules.requireDailyEntriesLimit(userId, Instant.now());

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        UserEntity userProxy = userRepository.getReferenceById(userId);
        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);
        ProjectEntity project = rules.resolveProject(workspaceId, request.projectId());
        Set<TagEntity> tags = tagService.resolveTags(workspaceId, request.tagIds());

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .workspace(workspaceProxy)
                .user(userProxy)
                .project(project)
                .tags(tags)
                .description(request.description())
                .startTime(Instant.now())
                .endTime(null)
                .duration(null)
                .build();

        return TimeEntryResponse.fromEntity(timeEntryRepository.save(entry));
    }

    @Transactional
    public TimeEntryResponse stopTimer(Long userId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        TimeEntryEntity activeEntry = timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .orElseThrow(() -> new BadRequestException(
                        TIMER_NO_ACTIVE,
                        "No active timer found to stop for user id=" + userId
                ));

        Instant end = Instant.now();
        rules.validateTimeInterval(activeEntry.getStartTime(), end);
        long durationInSecs = rules.calculateDurationInSeconds(activeEntry.getStartTime(), end);
        long maxSeconds = limitsService.getMaxEntryDurationSeconds();

        // Обрезка конца записи до максимальной длительности
        if (maxSeconds >= 0 && durationInSecs > maxSeconds) {
            log.warn("Timer for user id={} exceeded max entry duration: {}s cut to {}s",
                    userId, durationInSecs, maxSeconds);
            end = activeEntry.getStartTime().plusSeconds(maxSeconds);
            durationInSecs = maxSeconds;
        }

        activeEntry.setEndTime(end);
        activeEntry.setDuration(durationInSecs);

        return TimeEntryResponse.fromEntity(timeEntryRepository.save(activeEntry));
    }

    public Optional<TimeEntryResponse> getCurrentTimer(Long userId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        return timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .map(TimeEntryResponse::fromEntity);
    }
}
