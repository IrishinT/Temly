package com.gitlab.tirishin.temly.models.dto.workspace;

import com.gitlab.tirishin.temly.entities.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;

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
                member.getWorkspace().getIsPersonal(),
                member.getRole()
        );
    }
}