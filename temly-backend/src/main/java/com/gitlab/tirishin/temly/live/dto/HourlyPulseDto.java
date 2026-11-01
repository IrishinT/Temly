package com.gitlab.tirishin.temly.live.dto;

public record HourlyPulseDto(
        int hour,
        long totalSeconds,
        int activeUsersCount
) {}
