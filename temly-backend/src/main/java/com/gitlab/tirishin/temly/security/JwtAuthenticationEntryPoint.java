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
 * Обрабатывает запросы к защищённым эндпоинтам
 * при отсутствии действующей аутентификации.
 * <p>
 * Передаёт исключение глобальному обработчику ошибок,
 * чтобы сохранить единый формат и локализацию ответа.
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
        // TODO: Предусмотреть обработку случая, когда resolver не смог обработать исключение.
        resolver.resolveException(request, response, null, authException);
    }
}
