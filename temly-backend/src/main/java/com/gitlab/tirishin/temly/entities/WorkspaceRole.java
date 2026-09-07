package com.gitlab.tirishin.temly.entities;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import static com.gitlab.tirishin.temly.entities.WorkspacePermission.*;

@Getter
@RequiredArgsConstructor
public enum WorkspaceRole {

    OWNER(EnumSet.allOf(WorkspacePermission.class)),

    ADMIN(EnumSet.of(
            WORKSPACE_UPDATE,
            MEMBERS_VIEW,
            MEMBERS_MANAGE,
            CLIENTS_MANAGE,
            PROJECTS_MANAGE,
            TAGS_MANAGE,
            TEAM_ACTIVITY_VIEW,
            ALL_REPORTS_VIEW,
            TIME_TRACK
    )),

    MANAGER(EnumSet.of(
            MEMBERS_VIEW,
            CLIENTS_MANAGE,
            PROJECTS_MANAGE,
            TAGS_MANAGE,
            TEAM_ACTIVITY_VIEW,
            ALL_REPORTS_VIEW,
            TIME_TRACK
    )),

    MEMBER(EnumSet.of(
            MEMBERS_VIEW,
            TIME_TRACK
    ));

    private final Set<WorkspacePermission> permissions;

    public boolean hasPermission(WorkspacePermission permission) {
        return permissions.contains(permission);
    }
}