package com.gitlab.tirishin.temly.user.service;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.user.dto.ChangePasswordRequest;
import com.gitlab.tirishin.temly.user.dto.UpdateProfileRequest;
import com.gitlab.tirishin.temly.user.dto.UserProfileResponse;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.PASSWORD_MISMATCH;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Получить данные профиля текущего пользователя
     */
    public UserProfileResponse getCurrentUserProfile(Long userId) {
        return userRepository.findById(userId)
                .map(UserProfileResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "User not found with id: " + userId));
    }

    /**
     * Обновить имя и фамилию текущего пользователя
     */
    @Transactional
    public UserProfileResponse updateCurrentUserProfile(Long userId, UpdateProfileRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "User not found with id: " + userId));

        user.setFirstName(request.firstName().trim().replaceAll("\\s+", " "));
        user.setLastName(request.lastName().trim().replaceAll("\\s+", " "));

        UserEntity updated = userRepository.save(user);
        return UserProfileResponse.fromEntity(updated);
    }

    /**
     * Сменить пароль авторизованного пользователя
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "User not found with id: " + userId));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException(PASSWORD_MISMATCH, "Incorrect current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }
}