package com.gitlab.tirishin.temly.models.dto.dashboard;

public record HourlyAveragePulseDto(
        int hour,
        long averageSeconds
) {}
