package com.gitlab.tirishin.temly.models.user;

import com.gitlab.tirishin.temly.entities.UserEntity;

public record UserProfileResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        boolean isVerified
) {
    public static UserProfileResponse fromEntity(UserEntity entity) {
        return new UserProfileResponse(
                entity.getId(),
                entity.getEmail(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.isVerified()
        );
    }
}