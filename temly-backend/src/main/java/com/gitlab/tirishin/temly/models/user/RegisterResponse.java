package com.gitlab.tirishin.temly.models.user;

public record RegisterResponse(
        Long userId,
        String email,
        String message
) {}