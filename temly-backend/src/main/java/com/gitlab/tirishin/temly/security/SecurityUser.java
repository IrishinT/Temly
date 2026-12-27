package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.user.entity.UserEntity;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

/**
 * Представление пользователя для Spring Security.
 * Отделяет данные аутентификации от JPA-сущности пользователя.
 */
@Getter
@RequiredArgsConstructor
public class SecurityUser implements UserDetails {

    private final Long id;
    private final String email;

    // TODO: Рассмотреть возможность не хранить хеш пароля в контексте безопасности при JWT-аутентификации.
    private final String password;
    private final boolean isVerified;
    private final long tokenVersion;

    public static SecurityUser fromEntity(UserEntity user) {
        return new SecurityUser(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.isVerified(),
                user.getTokenVersion()
        );
    }

    // Роли и разрешения зависят от рабочего пространства,
    // поэтому не хранятся в модели аутентификации пользователя.
    @Override
    @NullMarked
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.emptyList();
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    @NullMarked
    public String getUsername() {
        return email;
    }

    // TODO: Проверить согласованность проверок активности и подтверждения аккаунта во всех сценариях аутентификации.
    @Override
    public boolean isEnabled() {
        return isVerified;
    }
}