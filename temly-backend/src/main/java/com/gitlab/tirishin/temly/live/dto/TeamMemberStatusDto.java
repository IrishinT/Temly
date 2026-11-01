package com.gitlab.tirishin.temly.live.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;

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