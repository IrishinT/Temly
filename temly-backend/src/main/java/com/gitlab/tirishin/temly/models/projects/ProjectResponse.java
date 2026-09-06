package com.gitlab.tirishin.temly.models.projects;

import com.gitlab.tirishin.temly.entities.ProjectEntity;

public record ProjectResponse (
        Long id,
        String name,
        boolean isArchived
) {
    public static ProjectResponse fromEntity(ProjectEntity entity) {
        return new ProjectResponse(entity.getId(), entity.getName(), entity.isArchived());
    }
}