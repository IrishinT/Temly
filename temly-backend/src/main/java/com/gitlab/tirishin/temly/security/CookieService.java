package com.gitlab.tirishin.temly.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class CookieService {

    public static final String REFRESH_TOKEN_COOKIE_NAME = "refresh_token";

    private static final String COOKIE_PATH = "/api/v1/auth";

    // TODO: Перейти на внедрение конфигурации через конструктор.
    @Value("${application.security.refresh-token.expiration-days:30}")
    private long refreshTokenExpirationDays;

    @Value("${application.security.cookie.secure:true}")
    private boolean cookieSecure;

    // TODO: Вынести общие параметры создания и удаления cookie в отдельный метод.
    /**
     * Создает HttpOnly Cookie с refresh токеном.
     */
    public ResponseCookie createRefreshTokenCookie(String rawRefreshToken) {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, rawRefreshToken)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(Duration.ofDays(refreshTokenExpirationDays))
                .build();
    }

    /**
     * Создает пустой Cookie с maxAge=0 (напр, для удаления токена из браузера).
     */
    public ResponseCookie deleteRefreshTokenCookie() {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(0)
                .build();
    }
}
