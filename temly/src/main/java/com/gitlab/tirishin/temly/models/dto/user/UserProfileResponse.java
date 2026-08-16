package com.gitlab.tirishin.temly.models.dto.user;

import com.gitlab.tirishin.temly.entities.UserEntity;

public record UserProfileResponse(
        Long id,
        String email
) {
    public static UserProfileResponse fromEntity(UserEntity entity) {
        return new UserProfileResponse(
                entity.getId(),
                entity.getEmail()
        );
    }
}
