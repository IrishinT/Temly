package com.gitlab.tirishin.temly.workspace.entity;

public enum WorkspacePermission {
    // Пространство
    WORKSPACE_UPDATE,
    WORKSPACE_DELETE,
    WORKSPACE_TRANSFER_OWNERSHIP,

    // Участники
    MEMBERS_VIEW,
    MEMBERS_MANAGE,

    // Справочники
    CLIENTS_MANAGE,
    PROJECTS_MANAGE,
    TAGS_MANAGE,

    // Мониторинг и отчетность
    TEAM_ACTIVITY_VIEW,
    ALL_REPORTS_VIEW,

    // Базовый трекинг
    TIME_TRACK
}