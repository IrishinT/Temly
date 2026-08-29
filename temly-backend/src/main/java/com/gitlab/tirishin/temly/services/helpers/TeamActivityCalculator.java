package com.gitlab.tirishin.temly.services.helpers;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.models.dto.teamactivity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;

@Slf4j
@Component
public class TeamActivityCalculator {

    /**
     * Безопасный парсинг часового пояса с fallback на UTC
     */
    public ZoneId parseZoneId(String tzString) {
        if (tzString == null || tzString.isBlank()) {
            return ZoneId.of("UTC");
        }
        try {
            return ZoneId.of(tzString.trim());
        } catch (Exception ex) {
            log.warn("Invalid timezone '{}' provided, falling back to UTC", tzString);
            return ZoneId.of("UTC");
        }
    }

    /**
     * Формирование списка участников с их статусами, таймерами и наработкой
     */
    public List<TeamMemberStatusDto> calculateMemberStatuses(
            List<WorkspaceMemberEntity> members,
            Map<Long, List<TimeEntryEntity>> entriesByUser,
            Map<Long, TimeEntryEntity> lastCompletedByUser,
            Instant startOfToday,
            Instant now,
            Long filterUserId,
            Long filterProjectId
    ) {
        List<TeamMemberStatusDto> result = new ArrayList<>();

        for (WorkspaceMemberEntity member : members) {
            Long userId = member.getUser().getId();

            if (filterUserId != null && !filterUserId.equals(userId)) {
                continue;
            }

            List<TimeEntryEntity> userEntries = entriesByUser.getOrDefault(userId, Collections.emptyList());

            TimeEntryEntity activeEntry = userEntries.stream()
                    .filter(e -> e.getEndTime() == null)
                    .findFirst()
                    .orElse(null);

            boolean isActive = activeEntry != null;

            if (filterProjectId != null) {
                boolean hasProjectEntry = userEntries.stream()
                        .anyMatch(e -> e.getProject() != null && filterProjectId.equals(e.getProject().getId()));
                if (!hasProjectEntry) {
                    continue;
                }
            }

            ActiveTimerDto activeTimerDto = getActiveTimerDto(isActive, activeEntry);

            LastCompletedEntryDto lastCompletedDto = null;
            if (!isActive) {
                TimeEntryEntity lastCompleted = lastCompletedByUser.get(userId);
                if (lastCompleted != null) {
                    lastCompletedDto = new LastCompletedEntryDto(
                            lastCompleted.getId(),
                            lastCompleted.getProject() != null ? lastCompleted.getProject().getId() : null,
                            lastCompleted.getProject() != null ? lastCompleted.getProject().getName() : null,
                            lastCompleted.getDescription(),
                            lastCompleted.getDuration() != null ? lastCompleted.getDuration() : 0L,
                            lastCompleted.getEndTime()
                    );
                }
            }

            long todayTrackedSeconds = calculateUserTodayTrackedSeconds(userEntries, startOfToday, now, filterProjectId);

            result.add(new TeamMemberStatusDto(
                    userId,
                    member.getUser().getEmail(),
                    member.getRole(),
                    isActive,
                    todayTrackedSeconds,
                    activeTimerDto,
                    lastCompletedDto
            ));
        }

        result.sort((a, b) -> {
            if (a.isActive() != b.isActive()) {
                return a.isActive() ? -1 : 1;
            }
            return Long.compare(b.todayTrackedSeconds(), a.todayTrackedSeconds());
        });

        return result;
    }

    private static ActiveTimerDto getActiveTimerDto(boolean isActive, TimeEntryEntity activeEntry) {
        ActiveTimerDto activeTimerDto = null;
        if (isActive) {
            activeTimerDto = new ActiveTimerDto(
                    activeEntry.getId(),
                    activeEntry.getProject() != null ? activeEntry.getProject().getId() : null,
                    activeEntry.getProject() != null ? activeEntry.getProject().getName() : null,
                    activeEntry.getDescription(),
                    activeEntry.getStartTime()
            );
        }
        return activeTimerDto;
    }

    /**
     * Фильтрация записей для построения графиков
     */
    public List<TimeEntryEntity> filterEntries(
            List<TimeEntryEntity> entries,
            Long filterUserId,
            Long filterProjectId
    ) {
        return entries.stream()
                .filter(e -> filterUserId == null || filterUserId.equals(e.getUser().getId()))
                .filter(e -> filterProjectId == null || (e.getProject() != null && filterProjectId.equals(e.getProject().getId())))
                .toList();
    }

    /**
     * Почасовой пульс команды (24 корзины: 0..23 ч)
     */
    public List<HourlyPulseDto> calculateHourlyPulse(
            List<TimeEntryEntity> entries,
            ZonedDateTime startOfDayZoned,
            Instant now
    ) {
        List<HourlyPulseDto> pulse = new ArrayList<>(24);

        for (int hour = 0; hour < 24; hour++) {
            ZonedDateTime slotStartZoned = startOfDayZoned.plusHours(hour);
            ZonedDateTime slotEndZoned = slotStartZoned.plusHours(1);

            Instant slotStart = slotStartZoned.toInstant();
            Instant slotEnd = slotEndZoned.toInstant();

            long totalSecondsInSlot = 0;
            Set<Long> uniqueUsersInSlot = new HashSet<>();

            for (TimeEntryEntity entry : entries) {
                Instant entryStart = entry.getStartTime().isBefore(slotStart) ? slotStart : entry.getStartTime();
                Instant rawEnd = entry.getEndTime() != null ? entry.getEndTime() : now;
                Instant entryEnd = rawEnd.isAfter(slotEnd) ? slotEnd : rawEnd;

                if (entryEnd.isAfter(entryStart) && entryStart.isBefore(slotEnd) && entryEnd.isAfter(slotStart)) {
                    long seconds = Duration.between(entryStart, entryEnd).toSeconds();
                    if (seconds > 0) {
                        totalSecondsInSlot += seconds;
                        uniqueUsersInSlot.add(entry.getUser().getId());
                    }
                }
            }

            pulse.add(new HourlyPulseDto(hour, totalSecondsInSlot, uniqueUsersInSlot.size()));
        }

        return pulse;
    }

    /**
     * Расчет долей проектов в процентах
     */
    public List<ProjectShareDto> calculateProjectShare(
            List<TimeEntryEntity> entries,
            Instant startOfToday,
            Instant now
    ) {
        Map<Long, String> projectNames = new HashMap<>();
        Map<Long, Long> projectSeconds = new HashMap<>();
        long grandTotalSeconds = 0;

        for (TimeEntryEntity entry : entries) {
            Instant entryStart = entry.getStartTime().isBefore(startOfToday) ? startOfToday : entry.getStartTime();
            Instant entryEnd = entry.getEndTime() != null ? entry.getEndTime() : now;

            if (entryEnd.isAfter(entryStart)) {
                long duration = Duration.between(entryStart, entryEnd).toSeconds();
                if (duration > 0) {
                    Long projectId = entry.getProject() != null ? entry.getProject().getId() : null;
                    String projectName = entry.getProject() != null ? entry.getProject().getName() : null;

                    projectNames.putIfAbsent(projectId, projectName);
                    projectSeconds.merge(projectId, duration, Long::sum);
                    grandTotalSeconds += duration;
                }
            }
        }

        List<ProjectShareDto> shares = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : projectSeconds.entrySet()) {
            Long projectId = entry.getKey();
            long seconds = entry.getValue();
            double percentage = grandTotalSeconds > 0
                    ? Math.round(((double) seconds / grandTotalSeconds * 100.0) * 100.0) / 100.0
                    : 0.0;

            shares.add(new ProjectShareDto(
                    projectId,
                    projectNames.get(projectId),
                    seconds,
                    percentage
            ));
        }

        shares.sort((a, b) -> Long.compare(b.totalSeconds(), a.totalSeconds()));
        return shares;
    }

    /**
     * Расчет сводной статистики команды
     */
    public TeamActivitySummaryDto calculateSummary(List<TeamMemberStatusDto> memberStatuses) {
        int activeCount = (int) memberStatuses.stream().filter(TeamMemberStatusDto::isActive).count();
        long totalSeconds = memberStatuses.stream().mapToLong(TeamMemberStatusDto::todayTrackedSeconds).sum();

        return new TeamActivitySummaryDto(
                memberStatuses.size(),
                activeCount,
                totalSeconds
        );
    }

    private long calculateUserTodayTrackedSeconds(
            List<TimeEntryEntity> entries,
            Instant startOfToday,
            Instant now,
            Long filterProjectId
    ) {
        long totalSeconds = 0;
        for (TimeEntryEntity entry : entries) {
            if (filterProjectId != null) {
                if (entry.getProject() == null || !filterProjectId.equals(entry.getProject().getId())) {
                    continue;
                }
            }

            Instant entryStart = entry.getStartTime().isBefore(startOfToday) ? startOfToday : entry.getStartTime();
            Instant entryEnd = entry.getEndTime() != null ? entry.getEndTime() : now;

            if (entryEnd.isAfter(entryStart)) {
                totalSeconds += Duration.between(entryStart, entryEnd).toSeconds();
            }
        }
        return totalSeconds;
    }
}