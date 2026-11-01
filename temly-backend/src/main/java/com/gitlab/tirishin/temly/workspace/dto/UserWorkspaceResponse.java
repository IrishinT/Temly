package com.gitlab.tirishin.temly.workspace.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;

public record UserWorkspaceResponse(
        Long id,
        String name,
        Boolean isPersonal,
        WorkspaceRole role
) {
    public static UserWorkspaceResponse fromMemberEntity(WorkspaceMemberEntity member) {
        return new UserWorkspaceResponse(
                member.getWorkspace().getId(),
                member.getWorkspace().getName(),
                member.getWorkspace().isPersonal(),
                member.getRole()
        );
    }
}