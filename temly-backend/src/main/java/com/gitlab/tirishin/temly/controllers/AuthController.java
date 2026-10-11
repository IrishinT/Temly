package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.user.*;
import com.gitlab.tirishin.temly.security.CookieService;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.AuthService;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CookieService cookieService;

    @PostMapping("/register")
    public ResponseEntity<@NonNull RegisterResponse> register(@Valid @RequestBody CreateUserRequest request) {
        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<@NonNull Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        authService.resendVerification(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/verify-email")
    public ResponseEntity<@NonNull AuthResponse> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        AuthService.AuthSessionResult result = authService.verifyEmail(request);

        ResponseCookie cookie = cookieService.createRefreshTokenCookie(result.rawRefreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.authResponse());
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