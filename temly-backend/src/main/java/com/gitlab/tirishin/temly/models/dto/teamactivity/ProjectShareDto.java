package com.gitlab.tirishin.temly.models.dto.teamactivity;

public record ProjectShareDto(
        Long projectId,
        String projectName,
        long totalSeconds,
        double percentage
) {}