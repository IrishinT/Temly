package com.gitlab.tirishin.temly.models.dto.timer;

import jakarta.validation.constraints.Size;

public record StartTimerRequest (
        Long projectId,

        @Size(max = 255, message = "Description cannot exceeds length of 255 characters")
        String description
) {
}
