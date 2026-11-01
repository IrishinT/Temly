package com.gitlab.tirishin.temly.analytics.helper;

import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import lombok.extern.slf4j.Slf4j;

import java.time.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
public class AnalyticsUtils {

    private AnalyticsUtils() {
    }

    public record EntryDaySegment(
            LocalDate date,
            long seconds,
            TimeEntryEntity entry
    ) {}

    /**
     * Нарезка записи времени по полуночам (00:00:00) в часовом поясе zoneId.
     * Если запись не пересекает полночь — вернется 1 сегмент с полным временем.
     * Если запись длится несколько дней — она расщепляется на суточные интервалы.
     */
    public static List<EntryDaySegment> splitByDay(TimeEntryEntity entry, ZoneId zoneId) {
        if (entry == null || entry.getStartTime() == null) {
            return Collections.emptyList();
        }

        Instant start = entry.getStartTime();
        Instant end = (entry.getEndTime() != null) ? entry.getEndTime() : Instant.now();

        if (!end.isAfter(start)) {
            return Collections.emptyList();
        }

        ZonedDateTime current = start.atZone(zoneId);
        ZonedDateTime endZoned = end.atZone(zoneId);
        List<EntryDaySegment> segments = new ArrayList<>();

        while (current.isBefore(endZoned)) {
            LocalDate currentDate = current.toLocalDate();
            // Полночь следующих суток с учетом перехода летнего/зимнего времени
            ZonedDateTime nextMidnight = currentDate.plusDays(1).atStartOfDay(zoneId);
            ZonedDateTime segmentEnd = nextMidnight.isBefore(endZoned) ? nextMidnight : endZoned;

            long seconds = Duration.between(current, segmentEnd).toSeconds();
            if (seconds > 0) {
                segments.add(new EntryDaySegment(currentDate, seconds, entry));
            }
            current = segmentEnd;
        }

        return segments;
    }

    /**
     * Парсинг часового пояса с fallback на UTC
     */
    public static ZoneId parseZoneId(String tzString) {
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
     * Расчет доли в процентах с округлением до 2 знаков
     */
    public static double calculatePercentage(long part, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return Math.round(((double) part / total * 100.0) * 100.0) / 100.0;
    }

    /**
     * Продолжительность записи времени в секундах
     */
    public static long getEffectiveDuration(TimeEntryEntity entry) {
        if (entry == null) {
            return 0L;
        }
        if (entry.getDuration() != null) {
            return entry.getDuration();
        }
        if (entry.getStartTime() != null && entry.getEndTime() != null) {
            return Math.max(0, Duration.between(entry.getStartTime(), entry.getEndTime()).toSeconds());
        }
        return 0L;
    }

}