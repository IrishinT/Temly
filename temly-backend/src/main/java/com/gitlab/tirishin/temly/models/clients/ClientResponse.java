package com.gitlab.tirishin.temly.models.clients;

import com.gitlab.tirishin.temly.entities.ClientEntity;
import com.gitlab.tirishin.temly.entities.PaletteColor;
import com.gitlab.tirishin.temly.models.projects.ProjectResponse;

import java.util.List;

public record ClientResponse(
        Long id,
        String name,
        PaletteColor color,
        String notes,
        boolean isArchived,
        List<ProjectResponse> projects
) {
    public static ClientResponse of(ClientEntity client, List<ProjectResponse> projects) {
        return new ClientResponse(
                client.getId(),
                client.getName(),
                client.getColor(),
                client.getNotes(),
                client.isArchived(),
                projects
        );
    }
}