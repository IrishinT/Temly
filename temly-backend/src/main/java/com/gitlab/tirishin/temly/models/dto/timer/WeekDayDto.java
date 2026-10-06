package com.gitlab.tirishin.temly.models.dto.timer;

import java.time.LocalDate;
import java.util.List;

public record WeekDayDto(
        LocalDate date,
        int dayOfWeek,
        long totalDurationSeconds,
        List<TimeEntryGroupDto> groups
) {}