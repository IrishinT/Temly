package com.gitlab.tirishin.temly.models.dto.dashboard;

import java.time.LocalDate;

/**
 * Затраченное время по проекту за один день.
 */
public record DailyProjectDurationDto(
        LocalDate date,
        long seconds
) {}
