package com.gitlab.tirishin.temly.auth.dto;

public record RegisterResponse(
        Long userId,
        String email,
        String message
) {}