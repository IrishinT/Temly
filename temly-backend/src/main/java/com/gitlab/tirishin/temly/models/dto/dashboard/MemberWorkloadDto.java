package com.gitlab.tirishin.temly.models.dto.dashboard;

/**
 * Фактическая выработка сотрудника за период.
 */
public record MemberWorkloadDto(
        Long userId,
        String userEmail,
        long totalSeconds,
        double percentage
) {}
