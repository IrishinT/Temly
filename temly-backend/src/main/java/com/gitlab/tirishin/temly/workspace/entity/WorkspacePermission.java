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
    TIME_TRACK,
    // Правка и удаление записей старше срока блокировки пространства
    TIME_LOCK_OVERRIDE,
    // Просмотр, правка и удаление записей времени других участников
    TIME_ENTRIES_MANAGE_ALL,
    // Просмотр истории изменений записей времени
    TIME_ENTRY_AUDIT_VIEW,
    // Просмотр журнала активности пространства
    WORKSPACE_ACTIVITY_VIEW,

    // Почасовые ставки: просмотр и изменение
    RATES_VIEW,
    RATES_MANAGE
}
