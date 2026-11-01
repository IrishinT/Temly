package com.gitlab.tirishin.temly.analytics.helper;

import com.gitlab.tirishin.temly.analytics.dto.dashboard.ClientShareDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.DashboardSummaryDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.HourlyAveragePulseDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.ProjectDurationDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.ProjectShareDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.TimelineDayDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.UserShareDto;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.UserTimelineDayDto;
import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils.getEffectiveDuration;

@Slf4j
@Component
public class DashboardCalculator {

    private record ClientKey(Long id, String name, PaletteColor color) {}
    private record ProjectKey(Long id, String name) {}

    public DashboardSummaryDto calculateSummary(List<TimeEntryEntity> entries, ZoneId zoneId) {
        long totalSeconds = 0;
        Set<LocalDate> activeDates = new HashSet<>();

        for (TimeEntryEntity entry : entries) {
            List<AnalyticsUtils.EntryDaySegment> segments = AnalyticsUtils.splitByDay(entry, zoneId);
            for (AnalyticsUtils.EntryDaySegment segment : segments) {
                totalSeconds += segment.seconds();
                activeDates.add(segment.date());
            }
        }

        long avgPerActiveDay = activeDates.isEmpty() ? 0 : totalSeconds / activeDates.size();
        return new DashboardSummaryDto(totalSeconds, avgPerActiveDay);
    }

    /**
     * Построение Вложенного бублика (Клиенты -> Проекты)
     */
    public List<ClientShareDto> calculateNestedClientShares(List<TimeEntryEntity> entries) {
        Map<ClientKey, Long> clientTotals = new HashMap<>();
        Map<ClientKey, Map<ProjectKey, Long>> clientProjectTotals = new HashMap<>();
        long grandTotalSeconds = 0;

        for (TimeEntryEntity entry : entries) {
            long duration = getEffectiveDuration(entry);
            if (duration <= 0) continue;

            grandTotalSeconds += duration;

            ClientKey cKey = getClientKey(entry);
            ProjectKey pKey = getProjectKey(entry);

            clientTotals.merge(cKey, duration, Long::sum);
            clientProjectTotals.computeIfAbsent(cKey, k -> new HashMap<>())
                    .merge(pKey, duration, Long::sum);
        }

        List<ClientShareDto> result = new ArrayList<>();
        for (Map.Entry<ClientKey, Long> cEntry : clientTotals.entrySet()) {
            ClientKey cKey = cEntry.getKey();
            long clientSeconds = cEntry.getValue();

            Map<ProjectKey, Long> pMap = clientProjectTotals.get(cKey);
            List<ProjectShareDto> projectShares = getProjectShareDtos(pMap, clientSeconds);

            // Сортируем проекты внутри клиента по убыванию времени
            projectShares.sort((a, b) -> Long.compare(b.totalSeconds(), a.totalSeconds()));
            double cPercent = AnalyticsUtils.calculatePercentage(clientSeconds, grandTotalSeconds);

            result.add(new ClientShareDto(
                    cKey.id(), cKey.name(), cKey.color(),
                    clientSeconds, cPercent, projectShares
            ));
        }

        // Сортируем клиентов по убыванию времени
        result.sort((a, b) -> Long.compare(b.totalSeconds(), a.totalSeconds()));
        return result;
    }

    private static List<ProjectShareDto> getProjectShareDtos(Map<ProjectKey, Long> pMap, long clientSeconds) {
        List<ProjectShareDto> projectShares = new ArrayList<>();

        for (Map.Entry<ProjectKey, Long> pEntry : pMap.entrySet()) {
            long projectSeconds = pEntry.getValue();
            double pPercent = AnalyticsUtils.calculatePercentage(projectSeconds, clientSeconds);
            projectShares.add(new ProjectShareDto(
                    pEntry.getKey().id(),
                    pEntry.getKey().name(),
                    projectSeconds,
                    pPercent
            ));
        }
        return projectShares;
    }

    /**
     * Расчет таймлайна (столбики по дням) с привязкой цветов клиентов
     */
    public List<TimelineDayDto> calculateTimeline(List<TimeEntryEntity> entries, Instant from, Instant to, ZoneId zoneId) {
        List<LocalDate> dates = getDatesBetween(from, to, zoneId);

        Map<LocalDate, List<AnalyticsUtils.EntryDaySegment>> segmentsByDate = entries.stream()
                .flatMap(e -> AnalyticsUtils.splitByDay(e, zoneId).stream())
                .collect(Collectors.groupingBy(AnalyticsUtils.EntryDaySegment::date));

        List<TimelineDayDto> timeline = new ArrayList<>(dates.size());
        for (LocalDate date : dates) {
            List<AnalyticsUtils.EntryDaySegment> daySegments = segmentsByDate.getOrDefault(date, Collections.emptyList());
            long dayTotalSeconds = 0;

            Map<ProjectKey, Long> projectSeconds = new HashMap<>();
            Map<ProjectKey, ClientKey> projectToClient = new HashMap<>();

            for (AnalyticsUtils.EntryDaySegment segment : daySegments) {
                long duration = segment.seconds();
                dayTotalSeconds += duration;

                TimeEntryEntity entry = segment.entry();
                ProjectKey pKey = getProjectKey(entry);
                ClientKey cKey = getClientKey(entry);
                projectToClient.putIfAbsent(pKey, cKey);
                projectSeconds.merge(pKey, duration, Long::sum);
            }

            List<ProjectDurationDto> breakdown = projectSeconds.entrySet().stream()
                    .map(e -> {
                        ProjectKey pKey = e.getKey();
                        ClientKey cKey = projectToClient.get(pKey);
                        return new ProjectDurationDto(pKey.id(), pKey.name(), cKey.id(), cKey.name(), cKey.color(), e.getValue());
                    })
                    .sorted((a, b) -> Long.compare(b.seconds(), a.seconds()))
                    .toList();

            timeline.add(new TimelineDayDto(date, dayTotalSeconds, breakdown));
        }
        return timeline;
    }

    /**
     * Пульс продуктивности по среднему значению за час
     */
    public List<HourlyAveragePulseDto> calculateAveragePulse(List<TimeEntryEntity> entries, Instant from, Instant to, ZoneId zoneId) {
        long[] hourBuckets = new long[24];

        // Считаем количество дней в периоде (минимум 1, чтобы избежать деления на 0)
        LocalDate startDate = from.atZone(zoneId).toLocalDate();
        LocalDate endDate = to.atZone(zoneId).toLocalDate();
        long totalDays = ChronoUnit.DAYS.between(startDate, endDate);
        if (totalDays < 1) totalDays = 1;

        for (TimeEntryEntity entry : entries) {
            Instant start = entry.getStartTime();
            Instant end = entry.getEndTime();
            if (start == null || end == null) continue;

            // Распределяем секунды по часовым корзинам (если задача идет с 14:45 до 16:15)
            ZonedDateTime current = start.atZone(zoneId);
            ZonedDateTime endZoned = end.atZone(zoneId);

            while (current.isBefore(endZoned)) {
                int hour = current.getHour();
                ZonedDateTime nextHour = current.truncatedTo(ChronoUnit.HOURS).plusHours(1);

                ZonedDateTime segmentEnd = nextHour.isBefore(endZoned) ? nextHour : endZoned;
                long secondsInSegment = Duration.between(current, segmentEnd).toSeconds();

                if (secondsInSegment > 0) {
                    hourBuckets[hour] += secondsInSegment;
                }
                current = segmentEnd;
            }
        }

        List<HourlyAveragePulseDto> pulse = new ArrayList<>(24);
        for (int i = 0; i < 24; i++) {
            pulse.add(new HourlyAveragePulseDto(i, hourBuckets[i] / totalDays));
        }
        return pulse;
    }

    private ClientKey getClientKey(TimeEntryEntity entry) {
        if (entry.getProject() != null && entry.getProject().getClient() != null) {
            return new ClientKey(
                    entry.getProject().getClient().getId(),
                    entry.getProject().getClient().getName(),
                    entry.getProject().getClient().getColor()
            );
        }
        return new ClientKey(null, null, null);
    }

    private ProjectKey getProjectKey(TimeEntryEntity entry) {
        if (entry.getProject() != null) {
            return new ProjectKey(entry.getProject().getId(), entry.getProject().getName());
        }
        return new ProjectKey(null, null);
    }

    private List<LocalDate> getDatesBetween(Instant from, Instant to, ZoneId zoneId) {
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
     * Расчет долей сотрудников за период (User Share Donut)
     */
    public List<UserShareDto> calculateUserShares(List<TimeEntryEntity> entries) {
        Map<Long, String> userEmails = new HashMap<>();
        Map<Long, String> userNames = new HashMap<>();
        Map<Long, Long> userSeconds = new HashMap<>();
        long grandTotal = 0;

        for (TimeEntryEntity entry : entries) {
            long duration = getEffectiveDuration(entry);
            Long uId = entry.getUser().getId();

            userEmails.putIfAbsent(uId, entry.getUser().getEmail());
            userNames.putIfAbsent(uId, entry.getUser().getFullName());
            userSeconds.merge(uId, duration, Long::sum);
            grandTotal += duration;
        }

        List<UserShareDto> shares = new ArrayList<>(userSeconds.size());
        for (Map.Entry<Long, Long> entry : userSeconds.entrySet()) {
            Long uId = entry.getKey();
            long seconds = entry.getValue();
            double percentage = AnalyticsUtils.calculatePercentage(seconds, grandTotal);
            shares.add(new UserShareDto(uId, userEmails.get(uId), userNames.get(uId), seconds, percentage));
        }

        shares.sort((a, b) -> Long.compare(b.totalSeconds(), a.totalSeconds()));
        return shares;
    }

    /**
     * Расчет таймлайна по дням с разбивкой по сотрудникам (User Timeline)
     */
    public List<UserTimelineDayDto> calculateUserTimeline(List<TimeEntryEntity> entries, Instant from, Instant to, ZoneId zoneId) {
        List<LocalDate> dates = getDatesBetween(from, to, zoneId);
        Map<LocalDate, List<AnalyticsUtils.EntryDaySegment>> segmentsByDate = entries.stream()
                .flatMap(e -> AnalyticsUtils.splitByDay(e, zoneId).stream())
                .collect(Collectors.groupingBy(AnalyticsUtils.EntryDaySegment::date));

        List<UserTimelineDayDto> timeline = new ArrayList<>(dates.size());
        for (LocalDate date : dates) {
            List<AnalyticsUtils.EntryDaySegment> daySegments =
                    segmentsByDate.getOrDefault(date, Collections.emptyList());
            long dayTotal = 0;

            Map<Long, String> userEmails = new HashMap<>();
            Map<Long, String> userNames = new HashMap<>();
            Map<Long, Long> userSeconds = new HashMap<>();

            for (AnalyticsUtils.EntryDaySegment segment : daySegments) {
                long duration = segment.seconds();
                dayTotal += duration;

                Long uId = segment.entry().getUser().getId();
                userEmails.putIfAbsent(uId, segment.entry().getUser().getEmail());
                userNames.putIfAbsent(uId, segment.entry().getUser().getFullName());
                userSeconds.merge(uId, duration, Long::sum);
            }

            List<UserTimelineDayDto.UserDurationDto> breakdown = userSeconds.entrySet().stream()
                    .map(e -> new UserTimelineDayDto.UserDurationDto(
                            e.getKey(), userEmails.get(e.getKey()), userNames.get(e.getKey()), e.getValue()))
                    .sorted((a, b) -> Long.compare(b.seconds(), a.seconds()))
                    .toList();

            timeline.add(new UserTimelineDayDto(date, dayTotal, breakdown));
        }
        return timeline;
    }

}