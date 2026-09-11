package com.gitlab.tirishin.temly.models.dto.dashboard;

public record ProjectShareDto(
        Long projectId,
        String projectName,
        long totalSeconds,
        double percentage
) {}