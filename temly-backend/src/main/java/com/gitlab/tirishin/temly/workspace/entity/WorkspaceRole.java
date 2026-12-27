package com.gitlab.tirishin.temly.workspace.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import static com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission.*;

// TODO: Реализовать наследование разрешений между ролями, чтобы не дублировать разрешения нижестоящих ролей.
@Getter
@RequiredArgsConstructor
public enum WorkspaceRole {

    OWNER(1000, EnumSet.allOf(WorkspacePermission.class)),

    ADMIN(10, EnumSet.of(
            WORKSPACE_UPDATE,
            MEMBERS_VIEW,
            MEMBERS_MANAGE,
            CLIENTS_MANAGE,
            PROJECTS_MANAGE,
            TAGS_MANAGE,
            TEAM_ACTIVITY_VIEW,
            ALL_REPORTS_VIEW,
            TIME_TRACK,
            TIME_LOCK_OVERRIDE,
            TIME_ENTRIES_MANAGE_ALL,
            TIME_ENTRY_AUDIT_VIEW,
            WORKSPACE_ACTIVITY_VIEW,
            RATES_VIEW,
            RATES_MANAGE
    )),

    MANAGER(5, EnumSet.of(
            MEMBERS_VIEW,
            CLIENTS_MANAGE,
            PROJECTS_MANAGE,
            TAGS_MANAGE,
            TEAM_ACTIVITY_VIEW,
            ALL_REPORTS_VIEW,
            TIME_TRACK,
            TIME_ENTRY_AUDIT_VIEW,
            RATES_VIEW
    )),

    MEMBER(1, EnumSet.of(
            MEMBERS_VIEW,
            TIME_TRACK
    ));

    private final int weight;

    // TODO: Сделать набор разрешений неизменяемым, чтобы исключить изменение полномочий ролей во время работы приложения.
    private final Set<WorkspacePermission> permissions;

    public boolean hasPermission(WorkspacePermission permission) {
        return permissions.contains(permission);
    }

    /**
     * Может ли текущая роль управлять целевой ролью (удалять, менять статус)
     */
    public boolean canManage(WorkspaceRole targetRole) {
        return this.weight > targetRole.weight;
    }

    /**
     * Может ли текущая роль назначить указанную роль
     */
    public boolean canAssign(WorkspaceRole roleToAssign) {
        return this.weight > roleToAssign.weight;
    }
}
