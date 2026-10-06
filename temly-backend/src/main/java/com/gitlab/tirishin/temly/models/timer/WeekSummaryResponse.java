package com.gitlab.tirishin.temly.models.timer;

import com.gitlab.tirishin.temly.models.dto.timer.WeekDayDto;

import java.time.LocalDate;
import java.util.List;

public record WeekSummaryResponse(
        LocalDate startDate,
        LocalDate endDate,
        long weekTotalDurationSeconds,
        List<WeekDayDto> days
) {}