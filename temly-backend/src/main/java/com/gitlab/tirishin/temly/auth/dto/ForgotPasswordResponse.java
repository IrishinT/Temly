package com.gitlab.tirishin.temly.auth.dto;

/**
 * Ответ на запрос сброса пароля: через сколько секунд можно запросить ссылку снова.
 */
public record ForgotPasswordResponse(
        long retryAfterSeconds
) {}
