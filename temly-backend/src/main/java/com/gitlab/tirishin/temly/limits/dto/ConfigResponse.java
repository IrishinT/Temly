package com.gitlab.tirishin.temly.limits.dto;

/**
 * Публичные настройки инстанса, доступные без авторизации (нужны экранам входа и регистрации)
 */
public record ConfigResponse(boolean registrationEnabled) {
}
