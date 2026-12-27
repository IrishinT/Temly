package com.gitlab.tirishin.temly.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component // TODO: Проверить не регистрируется ли фильтр дополнительно в servlet-контейнере помимо Spring Security
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        // Отсутствие токена не является ошибкой: запрос может быть публичным.
        // Необходимость аутентификации определяется в SecurityConfig.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) { // TODO: проверитьк корректность обработки формата заголовка и регистра символов
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7); // TODO: магическое число - избавиться от него

        try {
            final String userEmail = jwtService.extractEmail(jwt);

            // Не перезаписываем уже установленную аутентификацию.
            // (если email извлечен и пользователь еще не аутентифицирован в SecurityContext)
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // Данные в JWT могут устареть, поэтому загружаем актуальное состояние аккаунта.
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                if (jwtService.isTokenValid(jwt, userDetails.getUsername()) && matchesAccount(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception ex) {
            // Не прерываем запрос: доступ к публичным эндпоинтам
            // возможен даже при невалидном токене.

            // TODO: Разделить ошибки валидации JWT и внутренние ошибки приложения.
            log.warn("Cannot set user authentication from JWT: {}", ex.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Проверяет, что токен по-прежнему относится к действующему аккаунту.
     * <p>
     * Проверка ID защищает от использования старого токена после удаления
     * аккаунта и повторной регистрации с тем же email.
     * <p>
     * Версия токена позволяет отзывать ранее выданные токены,
     * не дожидаясь окончания срока их действия.
     */
    // TODO: Перенести проверку соответствия токена аккаунту в JwtService.
    private boolean matchesAccount(String jwt, UserDetails userDetails) {
        return userDetails instanceof SecurityUser user
                && user.isEnabled()
                && user.getId().equals(jwtService.extractUserId(jwt))
                && jwtService.extractTokenVersion(jwt) == user.getTokenVersion();
    }
}
