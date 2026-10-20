package com.gitlab.tirishin.temly.limits.dto;

import java.util.List;

/**
 * Публичные настройки инстанса, доступные без авторизации (нужны экранам входа и регистрации).
 * registrationAllowedDomains: разрешённые домены почты в нижнем регистре, пустой список означает любой домен.
 */
public record ConfigResponse(boolean registrationEnabled, List<String> registrationAllowedDomains) {
}
