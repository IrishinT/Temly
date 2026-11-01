package com.gitlab.tirishin.temly.analytics.dto.dashboard;

import java.time.LocalDate;
import java.util.List;

public record UserTimelineDayDto(
        LocalDate date,
        long totalSeconds,
        List<UserDurationDto> userBreakdown
) {
    public record UserDurationDto(
            Long userId,
            String userEmail,
            String userName,
            long seconds
    ) {}
}
