package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.user.ChangePasswordRequest;
import com.gitlab.tirishin.temly.models.user.UpdateProfileRequest;
import com.gitlab.tirishin.temly.models.user.UserProfileResponse;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "User Profile", description = "Управление профилем пользователя и учетными данными")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "Получить данные профиля текущего пользователя")
    @GetMapping("/me")
    public ResponseEntity<@NonNull UserProfileResponse> getCurrentUser(@AuthenticationPrincipal SecurityUser currentUser) {
        UserProfileResponse response = userService.getCurrentUserProfile(currentUser.getId());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Обновить имя и фамилию текущего пользователя")
    @PutMapping("/me")
    public ResponseEntity<@NonNull UserProfileResponse> updateCurrentUser(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        UserProfileResponse response = userService.updateCurrentUserProfile(currentUser.getId(), request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Сменить пароль текущего пользователя")
    @PostMapping("/me/password")
    public ResponseEntity<@NonNull Void> changePassword(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userService.changePassword(currentUser.getId(), request);
        return ResponseEntity.ok().build();
    }
}