package com.gitlab.tirishin.temly.live.dto;

import java.time.Instant;

public record LastCompletedEntryDto(
        Long timeEntryId,
        Long projectId,
        String projectName,
        String description,
        long durationSeconds,
        Instant endTime
) {}