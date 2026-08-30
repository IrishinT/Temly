package com.gitlab.tirishin.temly.services.helpers;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.ZoneId;

@Slf4j
public class AnalyticsUtils {

    private AnalyticsUtils() {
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