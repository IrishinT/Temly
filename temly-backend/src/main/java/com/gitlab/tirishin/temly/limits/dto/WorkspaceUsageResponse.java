package com.gitlab.tirishin.temly.limits.dto;

/**
 * Занятость ресурсов текущего пространства относительно лимитов.
 */
public record WorkspaceUsageResponse(
        UsageItem clients,
        UsageItem projects,
        UsageItem tags,
        UsageItem members
) {

    /**
     * Сколько уже создано и сколько разрешено. Если лимит не задан (-1), used равен null: количество не считается.
     */
    public record UsageItem(Long used, long limit) {
    }
}
