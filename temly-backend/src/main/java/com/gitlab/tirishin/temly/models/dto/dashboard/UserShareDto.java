package com.gitlab.tirishin.temly.models.dto.dashboard;

public record UserShareDto(
        Long userId,
        String userEmail,
        long totalSeconds,
        double percentage
) {}
