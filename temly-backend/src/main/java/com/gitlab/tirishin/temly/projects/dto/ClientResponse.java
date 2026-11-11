package com.gitlab.tirishin.temly.projects.dto;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;

import java.math.BigDecimal;
import java.util.List;

/**
 * hourlyRate заполняется только для ролей с правом RATES_VIEW, для остальных null.
 */
public record ClientResponse(
        Long id,
        String name,
        PaletteColor color,
        String notes,
        boolean isArchived,
        BigDecimal hourlyRate,
        List<ProjectResponse> projects
) {
    public static ClientResponse of(ClientEntity client, List<ProjectResponse> projects, boolean canViewRate) {
        return new ClientResponse(
                client.getId(),
                client.getName(),
                client.getColor(),
                client.getNotes(),
                client.isArchived(),
                canViewRate ? client.getHourlyRate() : null,
                projects
        );
    }
}