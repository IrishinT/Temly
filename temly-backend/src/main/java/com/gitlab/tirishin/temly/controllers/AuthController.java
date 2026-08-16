package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.dto.user.AuthResponse;
import com.gitlab.tirishin.temly.models.dto.user.AuthenticateUserRequest;
import com.gitlab.tirishin.temly.models.dto.user.CreateUserRequest;
import com.gitlab.tirishin.temly.models.dto.user.UserProfileResponse;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.AuthService;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<@NonNull AuthResponse> register(@Valid @RequestBody CreateUserRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<@NonNull AuthResponse> login(@Valid @RequestBody AuthenticateUserRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<@NonNull UserProfileResponse> getCurrentUser(@AuthenticationPrincipal SecurityUser currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("error.access_denied");
        }

        UserProfileResponse response = authService.getCurrentUserProfile(currentUser.getId());
        return ResponseEntity.ok(response);
    }
}
