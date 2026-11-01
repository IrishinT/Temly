package com.gitlab.tirishin.temly.timer.dto;

import java.time.LocalDate;
import java.util.List;

public record WeekSummaryResponse(
        LocalDate startDate,
        LocalDate endDate,
        long weekTotalDurationSeconds,
        List<WeekDayDto> days
) {}