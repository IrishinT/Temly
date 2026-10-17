package com.gitlab.tirishin.temly.models.user;

/**
 * Ответ на повторную отправку письма: сколько секунд ждать до следующей отправки.
 * Одинаковая форма для всех случаев, чтобы не раскрывать статус аккаунта.
 */
public record ResendVerificationResponse(
        long retryAfterSeconds
) {}
