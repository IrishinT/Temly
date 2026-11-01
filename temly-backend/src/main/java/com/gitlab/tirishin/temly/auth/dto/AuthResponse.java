package com.gitlab.tirishin.temly.auth.dto;

public record AuthResponse(
        String token,
        Long userId,
        String email,
        Long defaultWorkspaceId
) {
}
