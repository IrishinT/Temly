package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.common.utils.DataMaskingUtils;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        // TODO: Проверить единообразие нормализации email во всём приложении и использовать Locale.ROOT для преобразования регистра.
        // TODO: Рассмотреть загрузку только необходимых для аутентификации полей пользователя вместо полной сущности UserEntity.
        return userRepository.findByEmail(email.trim().toLowerCase())
                // TODO: Проверить, не дублируется ли проверка активности аккаунта в других компонентах аутентификации.
                .filter(UserEntity::isActive)
                .map(SecurityUser::fromEntity)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + DataMaskingUtils.maskEmail(email)));
    }
}
