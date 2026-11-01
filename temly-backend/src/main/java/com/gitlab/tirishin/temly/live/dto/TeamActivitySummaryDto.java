package com.gitlab.tirishin.temly.live.dto;

public record TeamActivitySummaryDto(
        int totalMembersCount,
        int activeMembersCount,
        long totalTrackedTodaySeconds
) {}
