package com.gitlab.tirishin.temly.models.dto.teamactivity;

import java.time.Instant;

public record ActiveTimerDto(
        Long timeEntryId,
        Long projectId,
        String projectName,
        String description,
        Instant startTime
) {}