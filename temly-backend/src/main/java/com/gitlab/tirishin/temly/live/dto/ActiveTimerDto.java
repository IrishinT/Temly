package com.gitlab.tirishin.temly.live.dto;

import java.time.Instant;

public record ActiveTimerDto(
        Long timeEntryId,
        Long projectId,
        String projectName,
        String description,
        Instant startTime
) {}