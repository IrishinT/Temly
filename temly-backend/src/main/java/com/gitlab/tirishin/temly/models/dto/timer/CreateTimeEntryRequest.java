package com.gitlab.tirishin.temly.models.dto.timer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateTimeEntryRequest (
        Long projectId,

        @Size(max = 255, message = "Description cannot exceeds length of 255 characters")
        String description,

        @NotNull(message = "Start time field is required")
        Instant startTime,

        @NotNull(message = "End time field is required")
        Instant endTime
) {

}
