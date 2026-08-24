package com.gitlab.tirishin.temly.models.dto.user;

public record AuthResponse(
        String token,
        Long userId,
        String email,
        Long defaultWorkspaceId
) {
}
