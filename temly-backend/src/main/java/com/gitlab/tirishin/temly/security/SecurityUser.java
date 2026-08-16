package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.entities.UserEntity;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Getter
@RequiredArgsConstructor
public class SecurityUser implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;

    public static SecurityUser fromEntity(UserEntity user) {
        return new SecurityUser(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash()
        );
    }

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

}
