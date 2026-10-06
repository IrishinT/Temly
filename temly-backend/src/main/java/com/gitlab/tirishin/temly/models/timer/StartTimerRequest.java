package com.gitlab.tirishin.temly.models.timer;

import jakarta.validation.constraints.Size;

import java.util.List;

public record StartTimerRequest (
        Long projectId,

        @Size(max = 255, message = "Description cannot exceeds length of 255 characters")
        String description,

        List<Long> tagIds
) {
}
