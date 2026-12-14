package com.gitlab.tirishin.temly.workspace.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;

import java.util.Set;

public record UserWorkspaceResponse(
        Long id,
        String name,
        Boolean isPersonal,
        WorkspaceRole role,
        Set<WorkspacePermission> permissions
) {
    public static UserWorkspaceResponse fromMemberEntity(WorkspaceMemberEntity member) {
        return new UserWorkspaceResponse(
                member.getWorkspace().getId(),
                member.getWorkspace().getName(),
                member.getWorkspace().isPersonal(),
                member.getRole(),
                Set.copyOf(member.getRole().getPermissions())
        );
    }
}
