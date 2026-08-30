package com.gitlab.tirishin.temly.models.dto.dashboard;

/**
 * Запись о самой крупной задаче за период (Top Time Eater).
 */
public record TopTimeEaterDto(
        Long timeEntryId,
        String description,
        Long projectId,
        String projectName,
        Long userId,
        String userEmail,
        long durationSeconds
) {}