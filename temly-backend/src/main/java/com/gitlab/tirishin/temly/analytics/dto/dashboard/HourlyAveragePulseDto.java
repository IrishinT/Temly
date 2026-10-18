package com.gitlab.tirishin.temly.analytics.dto.dashboard;

public record HourlyAveragePulseDto(
        int hour,
        long averageSeconds
) {}
