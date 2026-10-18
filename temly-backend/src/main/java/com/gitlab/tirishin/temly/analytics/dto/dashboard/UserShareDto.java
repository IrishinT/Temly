package com.gitlab.tirishin.temly.analytics.dto.dashboard;

public record UserShareDto(
        Long userId,
        String userEmail,
        String userName,
        long totalSeconds,
        double percentage
) {}
