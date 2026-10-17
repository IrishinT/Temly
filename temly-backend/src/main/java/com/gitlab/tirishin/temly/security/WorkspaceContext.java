package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.entities.WorkspaceRole;

public record WorkspaceContext(
        Long workspaceId,
        WorkspaceRole role,
        boolean personal
) {
}