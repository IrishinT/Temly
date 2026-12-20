package com.gitlab.tirishin.temly.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = CookieService.class)
@TestPropertySource(properties = {
        "application.security.refresh-token.expiration-days=3",
        "application.security.cookie.secure=true"
})
class CookieServiceTest {

    @Autowired private CookieService cookieService;

    @Test
    void refreshCookieCarriesTokenAndSecurityAttributes() {
        var cookie = cookieService.createRefreshTokenCookie("opaque-token");

        assertThat(cookie.getName()).isEqualTo(CookieService.REFRESH_TOKEN_COOKIE_NAME);
        assertThat(cookie.getValue()).isEqualTo("opaque-token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(3));
    }

    @Test
    void deleteCookieTargetsSameCookieAndExpiresImmediately() {
        var cookie = cookieService.deleteRefreshTokenCookie();

        assertThat(cookie.getName()).isEqualTo(CookieService.REFRESH_TOKEN_COOKIE_NAME);
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(cookie.getMaxAge()).isZero();
    }
}
