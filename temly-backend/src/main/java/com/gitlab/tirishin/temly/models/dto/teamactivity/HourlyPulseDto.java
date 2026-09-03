package com.gitlab.tirishin.temly.models.dto.teamactivity;

public record HourlyPulseDto(
        int hour,
        long totalSeconds,
        int activeUsersCount
) {}
