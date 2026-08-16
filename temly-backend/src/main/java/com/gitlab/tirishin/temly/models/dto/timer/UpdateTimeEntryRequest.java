package com.gitlab.tirishin.temly.models.dto.timer;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record UpdateTimeEntryRequest (
        Long projectId,

        @Size(max = 255, message = "Description cannot exceeds length of 255 characters")
        String description,

        Instant startTime,

        Instant endTime
) {
}
