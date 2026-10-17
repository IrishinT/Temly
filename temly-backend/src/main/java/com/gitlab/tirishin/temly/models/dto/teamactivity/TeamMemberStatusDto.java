package com.gitlab.tirishin.temly.models.dto.teamactivity;

import com.gitlab.tirishin.temly.entities.WorkspaceRole;

public record TeamMemberStatusDto(
        Long userId,
        String email,
        String userName,
        WorkspaceRole role,
        boolean isActive,
        long todayTrackedSeconds,
        ActiveTimerDto currentTimer,
        LastCompletedEntryDto lastCompletedEntry
) {}