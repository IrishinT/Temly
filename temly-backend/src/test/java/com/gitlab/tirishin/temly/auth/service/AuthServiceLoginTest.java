package com.gitlab.tirishin.temly.auth.service;

import com.gitlab.tirishin.temly.auth.dto.AuthenticateUserRequest;
import com.gitlab.tirishin.temly.auth.repo.RefreshTokenRepository;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import com.gitlab.tirishin.temly.common.exception.RateLimitException;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.TokenService;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceLoginTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private LoginAttemptService loginAttemptService;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private TokenService tokenService;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshTokenExpirationDays", 30L);
    }

    private AuthenticateUserRequest request() {
        // Email приходит в произвольном регистре и с пробелами, сервис нормализует его
        return new AuthenticateUserRequest("  User@Example.com ", "secret");
    }

    @Test
    void lockedEmail_isRejectedWithoutCheckingPassword() {
        doThrow(new RateLimitException(ErrorCode.TOO_MANY_LOGIN_ATTEMPTS, 60, "locked"))
                .when(loginAttemptService).checkNotLocked(EMAIL);

        assertThrows(RateLimitException.class, () -> authService.login(request()));

        verifyNoInteractions(authenticationManager, transactionTemplate);
        verify(loginAttemptService, never()).recordFailure(any());
        verify(loginAttemptService, never()).reset(any());
    }

    @Test
    void badCredentials_recordsFailureAndRethrows() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request()));

        verify(loginAttemptService).recordFailure(EMAIL);
        verify(loginAttemptService, never()).reset(any());
        verifyNoInteractions(transactionTemplate);
    }

    @Test
    void notVerifiedAccount_isNotCountedAsFailedAttempt() {
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("not verified"));

        assertThrows(DisabledException.class, () -> authService.login(request()));

        verify(loginAttemptService, never()).recordFailure(any());
        verify(loginAttemptService, never()).reset(any());
    }

    @Test
    void successfulLogin_resetsCounterAndCreatesSession() {
        UserEntity user = UserEntity.builder().id(1L).email(EMAIL).passwordHash("hash").build();
        when(transactionTemplate.execute(any())).thenAnswer(invocation ->
                ((TransactionCallback<?>) invocation.getArgument(0)).doInTransaction(null));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(tokenService.generateTokenPair()).thenReturn(new TokenService.TokenPair("raw", "hash"));
        when(workspaceMemberRepository.findAllByUserId(1L)).thenReturn(List.of());
        when(jwtService.generateToken(1L, EMAIL)).thenReturn("jwt");

        AuthService.AuthSessionResult result = authService.login(request());

        assertEquals("jwt", result.authResponse().token());
        assertEquals("raw", result.rawRefreshToken());
        verify(loginAttemptService).reset(EMAIL);
        verify(loginAttemptService, never()).recordFailure(any());
        verify(refreshTokenRepository).save(any());
    }
}
