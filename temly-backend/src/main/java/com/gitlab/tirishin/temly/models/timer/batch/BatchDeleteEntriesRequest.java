package com.gitlab.tirishin.temly.models.timer.batch;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BatchDeleteEntriesRequest(
        @NotEmpty(message = "List of IDs cannot be empty")
        List<@NotNull(message = "ID cannot be null") Long> ids
) {}