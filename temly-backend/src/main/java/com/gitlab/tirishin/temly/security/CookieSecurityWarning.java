package com.gitlab.tirishin.temly.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Предупреждает в логе на проде, если refresh-токен передаётся без флага Secure (HTTP).
 */
@Slf4j
@Component
@Profile("prod")
public class CookieSecurityWarning {

    @Value("${application.security.cookie.secure:false}")
    private boolean cookieSecure;

    @EventListener(ApplicationReadyEvent.class)
    public void warnIfCookieNotSecure() {
        if (!cookieSecure) {
            log.warn("Refresh token cookie is sent without Secure flag (COOKIE_SECURE=false)! " +
                    "Enable HTTPS and set COOKIE_SECURE=true for production");
        }
    }
}
