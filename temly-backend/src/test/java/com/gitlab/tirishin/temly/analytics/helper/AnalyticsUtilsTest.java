package com.gitlab.tirishin.temly.analytics.helper;

import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsUtilsTest {

    private final ZoneId zoneId = ZoneId.of("Europe/Moscow"); // UTC+3

    @Test
    void shouldNotSplitTaskWithinSameDay() {
        LocalDate day = LocalDate.of(2026, 9, 1);
        Instant start = day.atTime(10, 0).atZone(zoneId).toInstant();
        Instant end = day.atTime(12, 30).atZone(zoneId).toInstant(); // 2.5 ч = 9000 сек

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .id(1L)
                .startTime(start)
                .endTime(end)
                .build();

        List<AnalyticsUtils.EntryDaySegment> segments = AnalyticsUtils.splitByDay(entry, zoneId);

        assertEquals(1, segments.size());
        assertEquals(day, segments.getFirst().date());
        assertEquals(9000L, segments.getFirst().seconds());
    }

    @Test
    void shouldSplitOvernightTaskAtMidnight() {
        LocalDate monday = LocalDate.of(2026, 8, 31);
        LocalDate tuesday = LocalDate.of(2026, 9, 1);

        // Начало в понедельник в 22:00, конец во вторник в 06:00 (всего 8 часов)
        Instant start = monday.atTime(22, 0).atZone(zoneId).toInstant();
        Instant end = tuesday.atTime(6, 0).atZone(zoneId).toInstant();

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .id(2L)
                .startTime(start)
                .endTime(end)
                .build();

        List<AnalyticsUtils.EntryDaySegment> segments = AnalyticsUtils.splitByDay(entry, zoneId);

        assertEquals(2, segments.size());

        // Сегмент 1: Понедельник с 22:00 до 00:00 (2 часа = 7200 сек)
        assertEquals(monday, segments.get(0).date());
        assertEquals(7200L, segments.get(0).seconds());

        // Сегмент 2: Вторник с 00:00 до 06:00 (6 часов = 21600 сек)
        assertEquals(tuesday, segments.get(1).date());
        assertEquals(21600L, segments.get(1).seconds());

        // Сумма сегментов строго равна полной длительности
        assertEquals(28800L, segments.get(0).seconds() + segments.get(1).seconds());
    }
}