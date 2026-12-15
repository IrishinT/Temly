package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.common.validation.SortValidator;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.tag.TagService;
import com.gitlab.tirishin.temly.timer.dto.CreateTimeEntryRequest;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.dto.UpdateTimeEntryRequest;
import com.gitlab.tirishin.temly.timer.dto.WeekSummaryResponse;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.helper.WeekSummaryCalculator;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogService;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceLockPolicy;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.REPORT_TOO_LARGE;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TimeEntryService {

    private static final Set<String> ALLOWED_SORT_PROPERTIES = Set.of(
            "startTime",
            "endTime",
            "duration"
    );

    private final TimeEntryRepository timeEntryRepository;
    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final TagService tagService;
    private final WeekSummaryCalculator weekSummaryCalculator;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceLockPolicy workspaceLockPolicy;
    private final TimeEntryRules rules;
    private final TimeEntryAccess access;
    private final TimeEntryAuditService auditService;
    private final WorkspaceActivityLogService activityLogService;

    @Transactional
    public TimeEntryResponse createManualEntry(Long userId, CreateTimeEntryRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        rules.validateTimeInterval(request.startTime(), request.endTime());
        rules.requireValidEntryTime(request.startTime());
        rules.requireValidEntryTime(request.endTime());
        limitsService.requireStartWithinBackdateLimit(request.startTime());
        rules.requireDailyEntriesLimit(userId, request.startTime());

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        UserEntity userProxy = userRepository.getReferenceById(userId);
        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);
        ProjectEntity project = rules.resolveProject(workspaceId, request.projectId());
        Set<TagEntity> tags = tagService.resolveTags(workspaceId, request.tagIds());

        long durationInSecs = rules.calculateDurationInSeconds(request.startTime(), request.endTime());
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
                .isManual(true)
                .build();

        TimeEntryEntity savedEntry = timeEntryRepository.save(entry);
        auditService.recordCreated(savedEntry, userId);
        activityLogService.record(
                workspaceId, userId, WorkspaceActivityEventType.TIME_ENTRY_CREATED,
                WorkspaceActivitySubjectType.TIME_ENTRY, savedEntry.getId(), null
        );
        return TimeEntryResponse.fromEntity(savedEntry);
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

        List<TimeEntryEntity> entries = timeEntryRepository.findAllForWeeklyTracker(workspaceId, userId, from, to);

        return weekSummaryCalculator.calculateWeek(entries, monday, sunday, zoneId, Instant.now());
    }

    public TimeEntryResponse getEntryById(Long userId, Long entryId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        return TimeEntryResponse.fromEntity(access.findEntryOrThrow(workspaceId, userId, entryId));
    }

    @Transactional
    public TimeEntryResponse updateEntry(Long userId, Long entryId, UpdateTimeEntryRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TimeEntryEntity entry = access.findEntryOrThrow(workspaceId, userId, entryId);
        workspaceLockPolicy.requireEntriesEditable(workspaceId, List.of(entry.getStartTime()));
        TimeEntryAuditService.Snapshot before = auditService.snapshot(entry);

        Long currentProjectId = entry.getProject() != null ? entry.getProject().getId() : null;

        // Время и проект старой записи не меняем: иначе часы можно переписать или перенести на другого клиента.
        // Проверка идёт до любых изменений, чтобы ошибка не оставляла частично обновлённую запись
        boolean timeChanged = (request.startTime() != null && !request.startTime().equals(entry.getStartTime()))
                || (request.endTime() != null && !request.endTime().equals(entry.getEndTime()));
        boolean projectChanged = !Objects.equals(currentProjectId, request.projectId());
        if (timeChanged || projectChanged) {
            limitsService.requireEntryUnlocked(entry.getStartTime());
        }

        if (request.description() != null) {
            entry.setDescription(request.description());
        }

        Long targetProjectId = request.projectId();
        if (!Objects.equals(currentProjectId, targetProjectId)) {
            // Смена на другой проект разрешена только если он активен
            entry.setProject(targetProjectId != null ? rules.resolveProject(workspaceId, targetProjectId) : null);
        }

        if (request.tagIds() != null) {
            entry.setTags(tagService.resolveTags(workspaceId, request.tagIds()));
        }

        Instant newStart = request.startTime() != null ? request.startTime() : entry.getStartTime();
        Instant newEnd = request.endTime() != null ? request.endTime() : entry.getEndTime();

        // Проверяем срок задним числом только когда начало действительно меняется
        if (!newStart.equals(entry.getStartTime())) {
            limitsService.requireStartWithinBackdateLimit(newStart);
        }

        rules.requireValidEntryTime(newStart);
        if (newEnd != null) {
            rules.requireValidEntryTime(newEnd);
            rules.validateTimeInterval(newStart, newEnd);
            long durationInSecs = rules.calculateDurationInSeconds(newStart, newEnd);
            limitsService.requireDurationWithinLimit(durationInSecs);
            entry.setDuration(durationInSecs);
        }

        if (!newStart.equals(entry.getStartTime()) || !Objects.equals(newEnd, entry.getEndTime())) {
            entry.setIsManual(true);
        }
        entry.setStartTime(newStart);
        entry.setEndTime(newEnd);
        access.markUpdated(entry, userId);

        TimeEntryEntity savedEntry = timeEntryRepository.save(entry);
        auditService.recordUpdated(savedEntry, userId, before);
        return TimeEntryResponse.fromEntity(savedEntry);
    }

    @Transactional
    public void deleteEntry(Long userId, Long entryId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TimeEntryEntity entry = access.findEntryOrThrow(workspaceId, userId, entryId);
        workspaceLockPolicy.requireEntriesEditable(workspaceId, List.of(entry.getStartTime()));
        auditService.recordDeleted(entry, userId);
        activityLogService.record(
                workspaceId,
                userId,
                WorkspaceActivityEventType.TIME_ENTRY_DELETED,
                WorkspaceActivitySubjectType.TIME_ENTRY,
                entry.getId(),
                Map.of(
                        "description", entry.getDescription() == null ? "" : entry.getDescription(),
                        "startTime", entry.getStartTime().toString()
                )
        );
        timeEntryRepository.delete(entry);
    }

    public List<TimeEntryResponse> getEntriesForPeriod(Long userId, Instant from, Instant to) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        rules.validateTimeInterval(from, to);
        limitsService.requireReportRangeWithinLimit(from, to);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        List<TimeEntryEntity> entries = timeEntryRepository.findAllByWorkspaceIdAndUserIdAndPeriodWithProject(
                workspaceId, userId, from, to, limitsService.rowsPage(limits.maxReportRows()));

        limitsService.requireListWithin(limits.maxReportRows(), entries, REPORT_TOO_LARGE);

        return entries.stream()
                .map(TimeEntryResponse::fromEntity)
                .toList();
    }
}
