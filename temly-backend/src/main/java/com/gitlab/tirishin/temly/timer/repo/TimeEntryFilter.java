package com.gitlab.tirishin.temly.timer.repo;

import java.time.Instant;
import java.util.List;

/**
 * Проверенные параметры выборки записей для отчётов и вкладки «Записи».
 * Пустой или null список означает «без фильтра по этому измерению».
 */
public record TimeEntryFilter(
        Long workspaceId,
        Instant from,
        Instant to,
        List<Long> userIds,
        List<Long> clientIds,
        List<Long> projectIds,
        boolean includeWithoutProject,
        List<Long> tagIds,
        String searchQuery
) {

    public boolean hasUsers() {
        return userIds != null && !userIds.isEmpty();
    }

    public boolean hasClients() {
        return clientIds != null && !clientIds.isEmpty();
    }

    public boolean hasProjects() {
        return projectIds != null && !projectIds.isEmpty();
    }

    public boolean hasTags() {
        return tagIds != null && !tagIds.isEmpty();
    }

    public boolean hasSearch() {
        return searchQuery != null && !searchQuery.isBlank();
    }
}
