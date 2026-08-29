package com.gitlab.tirishin.temly.models.dto.teamactivity;

public record TeamActivitySummaryDto(
        int totalMembersCount,
        int activeMembersCount,
        long totalTrackedTodaySeconds
) {}
