package com.gitlab.tirishin.temly.timer.helper;

import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.tag.dto.TagResponse;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryGroupDto;
import com.gitlab.tirishin.temly.timer.dto.WeekDayDto;
import com.gitlab.tirishin.temly.timer.dto.WeekSummaryResponse;
import com.gitlab.tirishin.temly.timer.dto.WeekTimeEntryItemDto;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class WeekSummaryCalculator {

    public WeekSummaryResponse calculateWeek(
            List<TimeEntryEntity> entries,
            LocalDate monday,
            LocalDate sunday,
            ZoneId zoneId,
            Instant now
    ) {
        // Распределяем записи по дням старта (БЕЗ нарезки по полуночи для трекера)
        Map<LocalDate, List<TimeEntryEntity>> entriesByDate = entries.stream()
                .collect(Collectors.groupingBy(e -> e.getStartTime().atZone(zoneId).toLocalDate()));

        List<WeekDayDto> days = new ArrayList<>(7);
        long weekTotalSeconds = 0;

        // 2. Идем от Воскресенья к Понедельнику (сверху вниз, свежие дни первыми)
        LocalDate currentDay = sunday;
        while (!currentDay.isBefore(monday)) {
            List<TimeEntryEntity> dayEntries = entriesByDate.getOrDefault(currentDay, Collections.emptyList());

            List<TimeEntryGroupDto> groups = buildGroupsForDay(dayEntries, zoneId, now);

            long dayTotalSeconds = groups.stream()
                    .mapToLong(TimeEntryGroupDto::totalDurationSeconds)
                    .sum();

            weekTotalSeconds += dayTotalSeconds;

            days.add(new WeekDayDto(
                    currentDay,
                    currentDay.getDayOfWeek().getValue(),
                    dayTotalSeconds,
                    groups
            ));

            currentDay = currentDay.minusDays(1);
        }

        return new WeekSummaryResponse(monday, sunday, weekTotalSeconds, days);
    }

    private List<TimeEntryGroupDto> buildGroupsForDay(
            List<TimeEntryEntity> dayEntries,
            ZoneId zoneId,
            Instant now
    ) {
        if (dayEntries.isEmpty()) {
            return Collections.emptyList();
        }

        // Группировка записей по уникальному синтетическому ключу (описание + проект + отсортированные теги)
        Map<String, List<WeekTimeEntryItemDto>> groupedEntries = new LinkedHashMap<>();

        for (TimeEntryEntity entry : dayEntries) {
            boolean isRunning = (entry.getEndTime() == null);
            long durationSeconds = isRunning
                    ? Math.max(0, Duration.between(entry.getStartTime(), now).toSeconds())
                    : AnalyticsUtils.getEffectiveDuration(entry);

            LocalDate startDay = entry.getStartTime().atZone(zoneId).toLocalDate();
            LocalDate endDay = (entry.getEndTime() != null ? entry.getEndTime() : now)
                    .atZone(zoneId).toLocalDate();
            int daysOffset = (int) ChronoUnit.DAYS.between(startDay, endDay);

            List<TagResponse> tags = mapTags(entry.getTags());
            String groupKey = buildGroupKey(entry);

            Long projectId = null;
            String projectName = null;
            Boolean isProjectArchived = false;
            Long clientId = null;
            String clientName = null;
            PaletteColor clientColor = null;

            if (entry.getProject() != null) {
                projectId = entry.getProject().getId();
                projectName = entry.getProject().getName();
                isProjectArchived = entry.getProject().isArchived();

                if (entry.getProject().getClient() != null) {
                    clientId = entry.getProject().getClient().getId();
                    clientName = entry.getProject().getClient().getName();
                    clientColor = entry.getProject().getClient().getColor();
                    isProjectArchived = isProjectArchived ? isProjectArchived : entry.getProject().getClient().isArchived();
                }
            }

            WeekTimeEntryItemDto itemDto = new WeekTimeEntryItemDto(
                    entry.getId(),
                    entry.getDescription(),
                    projectId,
                    projectName,
                    isProjectArchived,
                    clientId,
                    clientName,
                    clientColor,
                    tags,
                    entry.getStartTime(),
                    entry.getOriginalStartTime(),
                    entry.getEndTime(),
                    durationSeconds,
                    daysOffset,
                    isRunning,
                    entry.getUpdatedAt(),
                    entry.getUpdatedBy() != null ? entry.getUpdatedBy().getId() : null,
                    entry.getUpdatedBy() != null ? entry.getUpdatedBy().getFullName() : null
            );

            groupedEntries.computeIfAbsent(groupKey, _ -> new ArrayList<>()).add(itemDto);
        }

        List<TimeEntryGroupDto> resultGroups = new ArrayList<>();

        for (Map.Entry<String, List<WeekTimeEntryItemDto>> entry : groupedEntries.entrySet()) {
            String groupKey = entry.getKey();
            List<WeekTimeEntryItemDto> items = entry.getValue();

            // Внутри группы записи сортируются от новых к старым
            items.sort((a, b) -> b.startTime().compareTo(a.startTime()));

            long groupDuration = items.stream().mapToLong(WeekTimeEntryItemDto::durationSeconds).sum();
            WeekTimeEntryItemDto sample = items.getFirst();

            resultGroups.add(new TimeEntryGroupDto(
                    groupKey,
                    sample.description(),
                    sample.projectId(),
                    sample.projectName(),
                    sample.isProjectArchived(),
                    sample.clientId(),
                    sample.clientName(),
                    sample.clientColor(),
                    sample.tags(),
                    groupDuration,
                    items
            ));
        }

        // Группы внутри дня сортируются по времени старта самой последней записи (сверху свежие)
        resultGroups.sort((a, b) -> b.entries().getFirst().startTime().compareTo(a.entries().getFirst().startTime()));
        return resultGroups;
    }

    private String buildGroupKey(TimeEntryEntity entry) {
        String desc = (entry.getDescription() != null) ? entry.getDescription().trim() : "";
        String projectIdStr = (entry.getProject() != null) ? String.valueOf(entry.getProject().getId()) : "null";
        return desc + ":::" + projectIdStr;
    }

    private List<TagResponse> mapTags(Set<TagEntity> tags) {
        if (tags == null || tags.isEmpty()) {
            return Collections.emptyList();
        }
        return tags.stream()
                .map(TagResponse::fromEntity)
                .sorted(Comparator.comparing(TagResponse::name))
                .toList();
    }
}
