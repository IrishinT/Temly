package com.gitlab.tirishin.temly.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Отвечает на запрос без действующей аутентификации (нет токена, он невалиден или истек).
 * <p>
 * Без собственной точки входа Spring Security отдает 403 без тела, и клиент не понимает,
 * что нужно обновить токен. Здесь исключение передается в GlobalExceptionHandler,
 * поэтому формат, локализация и сериализация ответа такие же, как у остальных ошибок.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver resolver;

    public JwtAuthenticationEntryPoint(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull AuthenticationException authException
    ) {
        resolver.resolveException(request, response, null, authException);
    }
}
