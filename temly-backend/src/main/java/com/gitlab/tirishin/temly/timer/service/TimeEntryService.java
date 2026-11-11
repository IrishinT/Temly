package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.common.validation.SortValidator;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.tag.TagService;
import com.gitlab.tirishin.temly.timer.dto.CreateTimeEntryRequest;
import com.gitlab.tirishin.temly.timer.dto.StartTimerRequest;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.dto.UpdateTimeEntryRequest;
import com.gitlab.tirishin.temly.timer.dto.WeekSummaryResponse;
import com.gitlab.tirishin.temly.timer.dto.batch.BatchUpdateEntriesRequest;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.helper.WeekSummaryCalculator;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceLockPolicy;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class TimeEntryService {

    private static final Set<String> ALLOWED_SORT_PROPERTIES = Set.of(
            "startTime",
            "endTime",
            "duration"
    );

    // Нижняя граница времени записи: < 2000г запись не принимается, независимо от backdate.
    private static final Instant MIN_ENTRY_TIME = Instant.parse("2000-01-01T00:00:00Z");

    private final TimeEntryRepository timeEntryRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final TagService tagService;
    private final WeekSummaryCalculator weekSummaryCalculator;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceLockPolicy workspaceLockPolicy;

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

        requireDailyEntriesLimit(userId, Instant.now());

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        UserEntity userProxy = userRepository.getReferenceById(userId);
        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);
        ProjectEntity project = resolveProject(workspaceId, request.projectId());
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

        TimeEntryEntity saved = timeEntryRepository.save(entry);
        return TimeEntryResponse.fromEntity(saved);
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
        validateTimeInterval(activeEntry.getStartTime(), end);
        long durationInSecs = calculateDurationInSeconds(activeEntry.getStartTime(), end);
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

        TimeEntryEntity updated = timeEntryRepository.save(activeEntry);
        return TimeEntryResponse.fromEntity(updated);
    }

    public Optional<TimeEntryResponse> getCurrentTimer(Long userId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        return timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .map(TimeEntryResponse::fromEntity);
    }

    @Transactional
    public TimeEntryResponse createManualEntry(Long userId, CreateTimeEntryRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        validateTimeInterval(request.startTime(), request.endTime());
        requireValidEntryTime(request.startTime());
        requireValidEntryTime(request.endTime());
        limitsService.requireStartWithinBackdateLimit(request.startTime());
        requireDailyEntriesLimit(userId, request.startTime());

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        UserEntity userProxy = userRepository.getReferenceById(userId);
        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);
        ProjectEntity project = resolveProject(workspaceId, request.projectId());
        Set<TagEntity> tags = tagService.resolveTags(workspaceId, request.tagIds());

        long durationInSecs = calculateDurationInSeconds(request.startTime(), request.endTime());

        limitsService.requireDurationWithinLimit(durationInSecs);

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .workspace(workspaceProxy)
                .user(userProxy)
                .project(project)
                .tags(tags)
                .description(request.description())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .duration(durationInSecs)
                .build();

        TimeEntryEntity saved = timeEntryRepository.save(entry);
        return TimeEntryResponse.fromEntity(saved);
    }

    public Page<@NonNull TimeEntryResponse> getAllEntries(Long userId, Pageable pageable) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        SortValidator.validateSort(pageable.getSort(), ALLOWED_SORT_PROPERTIES);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        return timeEntryRepository.findAllByWorkspaceIdAndUserIdOrderByStartTimeDesc(workspaceId, userId, pageable)
                .map(TimeEntryResponse::fromEntity);
    }

    /**
     * Получить недельный отчет трекера с агрегацией по дням (Вс -> Пн) и группам задач
     */
    public WeekSummaryResponse getWeekSummary(Long userId, LocalDate date, String tzString) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ZoneId zoneId = AnalyticsUtils.parseZoneId(tzString);

        // Если дата не передана — берем текущую дату в таймзоне пользователя
        LocalDate targetDate = (date != null) ? date : LocalDate.now(zoneId);

        // Определяем границы недели (Пн 00:00:00 — Вс 23:59:59)
        LocalDate monday = targetDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = targetDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        Instant from = monday.atStartOfDay(zoneId).toInstant();
        Instant to = sunday.plusDays(1).atStartOfDay(zoneId).toInstant();

        // Загружаем записи за неделю с жадной загрузкой связей
        List<TimeEntryEntity> entries = timeEntryRepository.findAllForWeeklyTracker(workspaceId, userId, from, to);

        return weekSummaryCalculator.calculateWeek(entries, monday, sunday, zoneId, Instant.now());
    }

    public TimeEntryResponse getEntryById(Long userId, Long entryId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TimeEntryEntity entry = findEntryOrThrow(workspaceId, userId, entryId);
        return TimeEntryResponse.fromEntity(entry);
    }

    @Transactional
    public TimeEntryResponse updateEntry(Long userId, Long entryId, UpdateTimeEntryRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TimeEntryEntity entry = findEntryOrThrow(workspaceId, userId, entryId);
        workspaceLockPolicy.requireEntriesEditable(workspaceId, List.of(entry.getStartTime()));

        Long currentProjectId = entry.getProject() != null ? entry.getProject().getId() : null;

        // Время и проект старой записи не меняем: иначе часы можно переписать или перенести на другого клиента.
        // Проверка идёт до любых изменений, чтобы ошибка не оставляла частично обновлённую запись
        boolean timeChanged = (request.startTime() != null && !request.startTime().equals(entry.getStartTime()))
                || (request.endTime() != null && !request.endTime().equals(entry.getEndTime()));
        boolean projectChanged = !Objects.equals(currentProjectId, request.projectId());
        if (timeChanged || projectChanged) {
            limitsService.requireEntryUnlocked(entry.getStartTime());
        }

        // Обновляем описание, если передано
        if (request.description() != null) {
            entry.setDescription(request.description());
        }

        // Обновляем проект, если передан
        Long targetProjectId = request.projectId();

        if (!Objects.equals(currentProjectId, targetProjectId))
            if (targetProjectId != null)
                entry.setProject(resolveProject(workspaceId, targetProjectId)); // Смена на другой проект разрешена только если он активен
            else
                entry.setProject(null);

        // Обновляем теги, если передан список
        if (request.tagIds() != null) {
            Set<TagEntity> tags = tagService.resolveTags(workspaceId, request.tagIds());
            entry.setTags(tags);
        }

        // Обновляем временные границы
        Instant newStart = request.startTime() != null ? request.startTime() : entry.getStartTime();
        Instant newEnd = request.endTime() != null ? request.endTime() : entry.getEndTime();

        // Проверяем срок задним числом только когда начало действительно меняется
        if (!newStart.equals(entry.getStartTime())) {
            limitsService.requireStartWithinBackdateLimit(newStart);
        }

        requireValidEntryTime(newStart);
        if (newEnd != null) {
            requireValidEntryTime(newEnd);
            validateTimeInterval(newStart, newEnd);
            long durationInSecs = calculateDurationInSeconds(newStart, newEnd);
            limitsService.requireDurationWithinLimit(durationInSecs);
            entry.setDuration(durationInSecs);
        }

        entry.setStartTime(newStart);
        entry.setEndTime(newEnd);

        TimeEntryEntity updated = timeEntryRepository.save(entry);
        return TimeEntryResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteEntry(Long userId, Long entryId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TimeEntryEntity entry = findEntryOrThrow(workspaceId, userId, entryId);
        workspaceLockPolicy.requireEntriesEditable(workspaceId, List.of(entry.getStartTime()));
        timeEntryRepository.delete(entry);
    }

    /**
     * Пакетное удаление записей времени
     */
    @Transactional
    public void batchDelete(Long userId, List<Long> ids) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Set<Long> uniqueIds = new HashSet<>(ids);

        limitsService.requireListWithin(limits.maxBatchSize(), uniqueIds, BATCH_TOO_LARGE);

        // Безопасная выборка: ищем только те записи, которые принадлежат текущему пользователю и воркспейсу
        List<TimeEntryEntity> entries = timeEntryRepository.findAllByWorkspaceIdAndUserIdAndIdIn(
                workspaceId, userId, uniqueIds
        );

        if (entries.isEmpty()) {
            return;
        }

        workspaceLockPolicy.requireEntriesEditable(
                workspaceId, entries.stream().map(TimeEntryEntity::getStartTime).toList()
        );

        // Удаление сущностей (JPA корректно удалит связи в join-таблице time_entry_tags)
        timeEntryRepository.deleteAll(entries);
    }

    /**
     * Пакетное обновление описания, проекта и тегов
     */
    @Transactional
    public List<TimeEntryResponse> batchUpdate(Long userId, BatchUpdateEntriesRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Set<Long> uniqueIds = new HashSet<>(request.ids());

        limitsService.requireListWithin(limits.maxBatchSize(), uniqueIds, BATCH_TOO_LARGE);

        List<TimeEntryEntity> entries = timeEntryRepository.findAllByWorkspaceIdAndUserIdAndIdIn(
                workspaceId, userId, uniqueIds
        );

        if (entries.size() != uniqueIds.size()) {
            throw new ResourceNotFoundException(
                    TIME_ENTRY_NOT_FOUND,
                    "One or more time entry IDs not found or access denied in workspace id=" + workspaceId
            );
        }

        workspaceLockPolicy.requireEntriesEditable(
                workspaceId, entries.stream().map(TimeEntryEntity::getStartTime).toList()
        );

        // Обработка проекта (назначаем, отвязываем или не трогаем)
        boolean shouldUpdateProject = false;
        ProjectEntity targetProject = null;

        if (Boolean.TRUE.equals(request.clearProject())) {
            shouldUpdateProject = true;
        } else if (request.projectId() != null) {
            shouldUpdateProject = true;
            targetProject = resolveProject(workspaceId, request.projectId());
        }

        // Обработка описания (меняем только если передано не-null)
        boolean shouldUpdateDescription = (request.description() != null);

        // Обработка тегов (null = не трогать, [] = очистить, [id, ...] = заменить)
        boolean shouldUpdateTags = (request.tagIds() != null);
        Set<TagEntity> targetTags = Collections.emptySet();
        if (shouldUpdateTags && !request.tagIds().isEmpty()) {
            targetTags = tagService.resolveTags(workspaceId, request.tagIds());
        }

        // Применяем изменения ко всем записям пакета
        for (TimeEntryEntity entry : entries) {
            if (shouldUpdateDescription) {
                entry.setDescription(request.description());
            }
            if (shouldUpdateProject) {
                entry.setProject(targetProject);
            }
            if (shouldUpdateTags) {
                entry.setTags(new HashSet<>(targetTags));
            }
        }

        List<TimeEntryEntity> updatedEntries = timeEntryRepository.saveAll(entries);
        return updatedEntries.stream()
                .map(TimeEntryResponse::fromEntity)
                .toList();
    }

    public List<TimeEntryResponse> getEntriesForPeriod(Long userId, Instant from, Instant to) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        validateTimeInterval(from, to);
        limitsService.requireReportRangeWithinLimit(from, to);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        List<TimeEntryEntity> entries = timeEntryRepository.findAllByWorkspaceIdAndUserIdAndPeriodWithProject(
                workspaceId, userId, from, to, limitsService.rowsPage(limits.maxReportRows()));

        limitsService.requireListWithin(limits.maxReportRows(), entries, REPORT_TOO_LARGE);

        return entries.stream()
                .map(TimeEntryResponse::fromEntity)
                .toList();
    }

    private TimeEntryEntity findEntryOrThrow(Long workspaceId, Long userId, Long entryId) {
        TimeEntryEntity entry = timeEntryRepository.findByIdAndWorkspaceId(entryId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        TIME_ENTRY_NOT_FOUND,
                        String.format("Time entry id=%d not found in workspace id=%d", entryId, workspaceId)
                ));

        if (!entry.getUser().getId().equals(userId)) {
            throw new AccessDeniedException(ACCESS_DENIED, "You do not have permission to modify this time entry");
        }

        return entry;
    }

    private ProjectEntity resolveProject(Long workspaceId, Long projectId) {
        if (projectId == null) {
            return null;
        }

        ProjectEntity project = projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PROJECT_NOT_FOUND,
                        String.format("Project id=%d not found in workspace id=%d", projectId, workspaceId)
                ));

        // Единый запрет на архивный проект или архивного клиента
        if (project.isArchived() || (project.getClient() != null && project.getClient().isArchived())) {
            throw new BadRequestException(
                    PROJECT_ARCHIVED,
                    "Cannot track time to an archived project"
            );
        }

        return project;
    }

    private void validateTimeInterval(Instant start, Instant end) {
        if (start != null && end != null && !end.isAfter(start)) {
            throw new BadRequestException(
                    INVALID_TIME_RANGE,
                    String.format("Validation failed: start time (%s) is after or equal to end time (%s)", start, end)
            );
        }
    }

    /**
     * Проверяет, что время записи не раньше 2000 года и не в будущем.
     * Допуск в минуту на расхождение часов клиента и сервера.
     */
    private void requireValidEntryTime(Instant time) {
        if (time.isBefore(MIN_ENTRY_TIME)) {
            throw new BadRequestException(
                    ENTRY_TOO_OLD,
                    String.format("Time %s is before %s", time, MIN_ENTRY_TIME)
            );
        }
        if (time.isAfter(Instant.now().plus(Duration.ofMinutes(1)))) {
            throw new BadRequestException(
                    ENTRY_IN_FUTURE,
                    String.format("Time %s is in the future", time)
            );
        }
    }

    /**
     * Проверяет суточный лимит записей пользователя во всех пространствах.
     * Сутки считаются по UTC от даты начала записи.
     */
    private void requireDailyEntriesLimit(Long userId, Instant startTime) {
        Instant dayStart = startTime.truncatedTo(ChronoUnit.DAYS);

        limitsService.requireBelow(limits.maxEntriesPerUserPerDay(),
                () -> timeEntryRepository.countByUserIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                        userId, dayStart, dayStart.plus(1, ChronoUnit.DAYS)),
                DAILY_ENTRIES_LIMIT_REACHED);
    }

    private long calculateDurationInSeconds(Instant start, Instant end) {
        return Duration.between(start, end).toSeconds();
    }

}
