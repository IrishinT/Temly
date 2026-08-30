package com.gitlab.tirishin.temly.services.helpers;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.models.dto.dashboard.*;
import com.gitlab.tirishin.temly.models.dto.teamactivity.ProjectShareDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class DashboardCalculator {

    /**
     * Генерация полного непрерывного списка дат между from и to в часовом поясе клиента
     */
    public List<LocalDate> getDatesBetween(Instant from, Instant to, ZoneId zoneId) {
        LocalDate startDate = from.atZone(zoneId).toLocalDate();
        LocalDate endDate = to.atZone(zoneId).toLocalDate();

        List<LocalDate> dates = new ArrayList<>();
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            dates.add(current);
            current = current.plusDays(1);
        }
        return dates;
    }

    /**
     * Расчет таймлайна по дням с сегментами проектов (Stacked Bar)
     */
    public List<TimelineDayDto> calculateTimeline(
            List<TimeEntryEntity> entries,
            List<LocalDate> dates,
            ZoneId zoneId
    ) {
        Map<LocalDate, List<TimeEntryEntity>> entriesByDate = entries.stream()
                .collect(Collectors.groupingBy(e -> e.getStartTime().atZone(zoneId).toLocalDate()));

        List<TimelineDayDto> timeline = new ArrayList<>(dates.size());
        for (LocalDate date : dates) {
            List<TimeEntryEntity> dayEntries = entriesByDate.getOrDefault(date, Collections.emptyList());
            long dayTotalSeconds = 0;

            Map<Long, String> projectNames = new HashMap<>();
            Map<Long, Long> projectSeconds = new HashMap<>();

            for (TimeEntryEntity entry : dayEntries) {
                long duration = getEffectiveDuration(entry);
                dayTotalSeconds += duration;

                Long projectId = entry.getProject() != null ? entry.getProject().getId() : null;
                String projectName = entry.getProject() != null ? entry.getProject().getName() : null;

                projectNames.putIfAbsent(projectId, projectName);
                projectSeconds.merge(projectId, duration, Long::sum);
            }

            List<ProjectDurationDto> breakdown = projectSeconds.entrySet().stream()
                    .map(e -> new ProjectDurationDto(e.getKey(), projectNames.get(e.getKey()), e.getValue()))
                    .sorted((a, b) -> Long.compare(b.seconds(), a.seconds()))
                    .toList();

            timeline.add(new TimelineDayDto(date, dayTotalSeconds, breakdown));
        }
        return timeline;
    }

    /**
     * Расчет точек для накопительной S-кривой (Cumulative Time Curve)
     */
    public List<CumulativePointDto> calculateCumulativeCurve(List<TimelineDayDto> timeline) {
        List<CumulativePointDto> result = new ArrayList<>(timeline.size());
        long runningSum = 0;
        for (TimelineDayDto day : timeline) {
            runningSum += day.totalSeconds();
            result.add(new CumulativePointDto(day.date(), runningSum));
        }
        return result;
    }

    /**
     * Расчет линий динамики для каждого проекта по дням (Project Trends Multi-line)
     */
    public List<ProjectTrendDto> calculateProjectTrends(
            List<TimeEntryEntity> entries,
            List<LocalDate> dates,
            ZoneId zoneId
    ) {
        Map<Long, String> projectMap = new HashMap<>();
        Map<Long, Map<LocalDate, Long>> durationByProjectAndDate = new HashMap<>();

        for (TimeEntryEntity entry : entries) {
            Long pId = entry.getProject() != null ? entry.getProject().getId() : null;
            String pName = entry.getProject() != null ? entry.getProject().getName() : null;
            LocalDate date = entry.getStartTime().atZone(zoneId).toLocalDate();
            long duration = getEffectiveDuration(entry);

            projectMap.putIfAbsent(pId, pName);
            durationByProjectAndDate
                    .computeIfAbsent(pId, k -> new HashMap<>())
                    .merge(date, duration, Long::sum);
        }

        List<ProjectTrendDto> trends = new ArrayList<>(projectMap.size());
        for (Map.Entry<Long, String> pEntry : projectMap.entrySet()) {
            Long pId = pEntry.getKey();
            String pName = pEntry.getValue();
            Map<LocalDate, Long> dayMap = durationByProjectAndDate.getOrDefault(pId, Collections.emptyMap());

            List<DailyProjectDurationDto> points = new ArrayList<>(dates.size());
            for (LocalDate date : dates) {
                points.add(new DailyProjectDurationDto(date, dayMap.getOrDefault(date, 0L)));
            }
            trends.add(new ProjectTrendDto(pId, pName, points));
        }

        return trends;
    }

    /**
     * Расчет долей проектов за период в процентах (Project Share Donut)
     */
    public List<ProjectShareDto> calculateProjectShares(List<TimeEntryEntity> entries) {
        Map<Long, String> projectNames = new HashMap<>();
        Map<Long, Long> projectSeconds = new HashMap<>();
        long grandTotalSeconds = 0;

        for (TimeEntryEntity entry : entries) {
            long duration = getEffectiveDuration(entry);
            Long projectId = entry.getProject() != null ? entry.getProject().getId() : null;
            String projectName = entry.getProject() != null ? entry.getProject().getName() : null;

            projectNames.putIfAbsent(projectId, projectName);
            projectSeconds.merge(projectId, duration, Long::sum);
            grandTotalSeconds += duration;
        }

        List<ProjectShareDto> shares = new ArrayList<>(projectSeconds.size());
        for (Map.Entry<Long, Long> entry : projectSeconds.entrySet()) {
            Long projectId = entry.getKey();
            long seconds = entry.getValue();

            double percentage = AnalyticsUtils.calculatePercentage(seconds, grandTotalSeconds);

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
     * Построение тепловой карты 7x24 (Heatmap)
     */
    public List<HeatmapCellDto> calculateHeatmap(List<TimeEntryEntity> entries, ZoneId zoneId) {
        long[][] grid = new long[8][24]; // 1-indexed for DayOfWeek (1=Пн .. 7=Вс)

        for (TimeEntryEntity entry : entries) {
            Instant current = entry.getStartTime();
            Instant end = entry.getEndTime();
            if (current == null || end == null || !end.isAfter(current)) {
                continue;
            }

            while (current.isBefore(end)) {
                ZonedDateTime zdt = current.atZone(zoneId);
                int dayOfWeek = zdt.getDayOfWeek().getValue();
                int hour = zdt.getHour();

                ZonedDateTime nextHourZdt = zdt.truncatedTo(ChronoUnit.HOURS).plusHours(1);
                Instant nextHour = nextHourZdt.toInstant();
                Instant sliceEnd = end.isBefore(nextHour) ? end : nextHour;

                long sliceSeconds = Duration.between(current, sliceEnd).toSeconds();
                if (sliceSeconds > 0) {
                    grid[dayOfWeek][hour] += sliceSeconds;
                }

                current = sliceEnd;
            }
        }

        List<HeatmapCellDto> cells = new ArrayList<>(7 * 24);
        for (int d = 1; d <= 7; d++) {
            for (int h = 0; h < 24; h++) {
                cells.add(new HeatmapCellDto(d, h, grid[d][h]));
            }
        }
        return cells;
    }

    /**
     * Расчет коридора рабочего дня (Start & End Time Corridor)
     */
    public List<WorkScheduleDayDto> calculateWorkSchedule(
            List<TimeEntryEntity> entries,
            List<LocalDate> dates,
            ZoneId zoneId
    ) {
        Map<LocalDate, List<TimeEntryEntity>> entriesByDate = entries.stream()
                .collect(Collectors.groupingBy(e -> e.getStartTime().atZone(zoneId).toLocalDate()));

        List<WorkScheduleDayDto> schedule = new ArrayList<>(dates.size());
        for (LocalDate date : dates) {
            List<TimeEntryEntity> dayEntries = entriesByDate.getOrDefault(date, Collections.emptyList());
            if (dayEntries.isEmpty()) {
                schedule.add(new WorkScheduleDayDto(date, null, null, 0));
                continue;
            }

            Instant earliestStart = dayEntries.stream()
                    .map(TimeEntryEntity::getStartTime)
                    .min(Instant::compareTo)
                    .orElse(null);

            Instant latestEnd = dayEntries.stream()
                    .map(TimeEntryEntity::getEndTime)
                    .filter(Objects::nonNull)
                    .max(Instant::compareTo)
                    .orElse(null);

            long dayTotal = dayEntries.stream()
                    .mapToLong(this::getEffectiveDuration)
                    .sum();

            schedule.add(new WorkScheduleDayDto(date, earliestStart, latestEnd, dayTotal));
        }
        return schedule;
    }

    /**
     * Выборка топ-5 самых крупных задач (Top Time Eaters)
     */
    public List<TopTimeEaterDto> calculateTopTimeEaters(List<TimeEntryEntity> entries, int limit) {
        return entries.stream()
                .sorted((a, b) -> Long.compare(getEffectiveDuration(b), getEffectiveDuration(a)))
                .limit(limit)
                .map(e -> new TopTimeEaterDto(
                        e.getId(),
                        e.getDescription(),
                        e.getProject() != null ? e.getProject().getId() : null,
                        e.getProject() != null ? e.getProject().getName() : null,
                        e.getUser().getId(),
                        e.getUser().getEmail(),
                        getEffectiveDuration(e)
                ))
                .toList();
    }

    /**
     * Расчет фактической загрузки сотрудников (Team Workload)
     */
    public List<MemberWorkloadDto> calculateTeamWorkload(List<TimeEntryEntity> entries) {
        Map<Long, String> userEmails = new HashMap<>();
        Map<Long, Long> userSeconds = new HashMap<>();
        long grandTotal = 0;

        for (TimeEntryEntity entry : entries) {
            Long uId = entry.getUser().getId();
            String email = entry.getUser().getEmail();
            long duration = getEffectiveDuration(entry);

            userEmails.putIfAbsent(uId, email);
            userSeconds.merge(uId, duration, Long::sum);
            grandTotal += duration;
        }

        List<MemberWorkloadDto> workload = new ArrayList<>(userSeconds.size());
        for (Map.Entry<Long, Long> entry : userSeconds.entrySet()) {
            Long uId = entry.getKey();
            long seconds = entry.getValue();
            double percentage = AnalyticsUtils.calculatePercentage(seconds, grandTotal);

            workload.add(new MemberWorkloadDto(uId, userEmails.get(uId), seconds, percentage));
        }

        workload.sort((a, b) -> Long.compare(b.totalSeconds(), a.totalSeconds()));
        return workload;
    }

    /**
     * Расчет сводных KPI-карточек
     */
    public DashboardSummaryDto calculateSummary(
            List<TimeEntryEntity> entries,
            int totalMembersCount,
            ZoneId zoneId
    ) {
        long totalSeconds = 0;
        Set<Long> uniqueUsers = new HashSet<>();
        Set<LocalDate> activeDates = new HashSet<>();

        for (TimeEntryEntity entry : entries) {
            totalSeconds += getEffectiveDuration(entry);
            uniqueUsers.add(entry.getUser().getId());
            activeDates.add(entry.getStartTime().atZone(zoneId).toLocalDate());
        }

        long avgPerActiveDay = activeDates.isEmpty() ? 0 : totalSeconds / activeDates.size();

        return new DashboardSummaryDto(
                totalSeconds,
                entries.size(),
                avgPerActiveDay,
                uniqueUsers.size(),
                totalMembersCount
        );
    }

    private long getEffectiveDuration(TimeEntryEntity entry) {
        if (entry.getDuration() != null) {
            return entry.getDuration();
        }
        if (entry.getStartTime() != null && entry.getEndTime() != null) {
            return Math.max(0, Duration.between(entry.getStartTime(), entry.getEndTime()).toSeconds());
        }
        return 0L;
    }
}