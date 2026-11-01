package com.gitlab.tirishin.temly.analytics.dto.dashboard;

public record ProjectShareDto(
        Long projectId,
        String projectName,
        long totalSeconds,
        double percentage
) {}