package com.gitlab.tirishin.temly.models.dto.dashboard;

import java.time.Instant;
import java.time.LocalDate;

public record WorkScheduleDayDto(
        LocalDate date,
        Instant earliestStart,
        Instant latestEnd,
        long totalSeconds
) {}