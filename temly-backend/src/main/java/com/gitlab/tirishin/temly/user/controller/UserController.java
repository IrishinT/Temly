package com.gitlab.tirishin.temly.user.controller;

import com.gitlab.tirishin.temly.auth.dto.AuthResponse;
import com.gitlab.tirishin.temly.auth.service.AuthService;
import com.gitlab.tirishin.temly.security.CookieService;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.user.dto.ChangePasswordRequest;
import com.gitlab.tirishin.temly.user.dto.UpdateProfileRequest;
import com.gitlab.tirishin.temly.user.dto.UserProfileResponse;
import com.gitlab.tirishin.temly.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "User Profile", description = "Управление профилем пользователя и учетными данными")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AuthService authService;
    private final CookieService cookieService;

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

    @Operation(summary = "Сменить пароль текущего пользователя. Возвращает новый access-токен и обновляет refresh-cookie")
    @PostMapping("/me/password")
    public ResponseEntity<@NonNull AuthResponse> changePassword(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        AuthService.AuthSessionResult result = authService.changePassword(currentUser.getId(), request);
        ResponseCookie cookie = cookieService.createRefreshTokenCookie(result.rawRefreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.authResponse());
    }
}