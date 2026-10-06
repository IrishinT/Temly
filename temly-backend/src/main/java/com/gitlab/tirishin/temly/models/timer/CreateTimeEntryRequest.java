package com.gitlab.tirishin.temly.models.timer;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record CreateTimeEntryRequest (
        Long projectId,

        @Size(max = 255, message = "Description cannot exceeds length of 255 characters")
        String description,

        @NotNull(message = "Start time field is required")
        Instant startTime,

        @NotNull(message = "End time field is required")
        Instant endTime,

        List<Long> tagIds
) {

}
