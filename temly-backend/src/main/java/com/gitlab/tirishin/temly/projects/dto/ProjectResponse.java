package com.gitlab.tirishin.temly.projects.dto;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;

public record ProjectResponse (
        Long id,
        String name,
        boolean isArchived,
        Long clientId,
        String clientName,
        PaletteColor clientColor
) {
    public static ProjectResponse fromEntity(ProjectEntity entity) {
        Long clientId = null;
        String clientName = null;
        PaletteColor clientColor = null;

        if (entity.getClient() != null) {
            clientId = entity.getClient().getId();
            clientName = entity.getClient().getName();
            clientColor = entity.getClient().getColor();
        }

        return new ProjectResponse(
                entity.getId(),
                entity.getName(),
                entity.isArchived(),
                clientId,
                clientName,
                clientColor
        );
    }
}