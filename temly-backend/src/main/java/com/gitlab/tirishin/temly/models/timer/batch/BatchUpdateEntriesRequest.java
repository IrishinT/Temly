package com.gitlab.tirishin.temly.models.timer.batch;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BatchUpdateEntriesRequest(
        @NotEmpty(message = "List of IDs cannot be empty")
        List<@NotNull(message = "ID cannot be null") Long> ids,

        @Size(max = 255, message = "Description cannot exceed length of 255 characters")
        String description,

        Long projectId,

        Boolean clearProject,

        List<Long> tagIds
) {}