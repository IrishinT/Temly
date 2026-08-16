package com.gitlab.tirishin.temly.models.dto.projects;

import com.gitlab.tirishin.temly.entities.ProjectEntity;

public record ProjectResponse (
        Long id,
        String name
) {
    public static ProjectResponse fromEntity(ProjectEntity entity) {
        return new ProjectResponse(entity.getId(), entity.getName());
    }

}
