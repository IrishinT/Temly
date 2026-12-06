package com.gitlab.tirishin.temly.user.controller;

import com.gitlab.tirishin.temly.security.CookieService;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest;
import com.gitlab.tirishin.temly.user.dto.AccountClosureResponse;
import com.gitlab.tirishin.temly.user.dto.CancelAccountClosureRequest;
import com.gitlab.tirishin.temly.user.service.AccountClosureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Locale;

@RestController
@RequiredArgsConstructor
public class AccountClosureController {
    private final AccountClosureService service;
    private final CookieService cookies;

    @PostMapping("/api/v1/users/me/closure")
    public ResponseEntity<AccountClosureResponse> request(@AuthenticationPrincipal SecurityUser user,
            @Valid @RequestBody AccountClosureRequest request, Locale locale) {
        Instant deadline = service.request(user.getId(), request, locale);
        return ResponseEntity.accepted()
                .header(HttpHeaders.SET_COOKIE, cookies.deleteRefreshTokenCookie().toString())
                .body(new AccountClosureResponse(deadline));
    }

    @PostMapping("/api/v1/auth/closure/cancel")
    public ResponseEntity<Void> cancel(@Valid @RequestBody CancelAccountClosureRequest request, Locale locale) {
        service.cancel(request.token(), locale);
        return ResponseEntity.noContent().build();
    }
}
