package com.gitlab.tirishin.temly.auth.service;

import com.gitlab.tirishin.temly.auth.dto.CreateUserRequest;
import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.REGISTRATION_DISABLED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.REGISTRATION_DOMAIN_NOT_ALLOWED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.USER_LIMIT_REACHED;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AuthServiceRegisterTest {

    @Mock
    private LimitsService limitsService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void shouldRejectBeforeAnyWorkWhenRegistrationIsDisabled() {
        doThrow(new LimitExceededException(REGISTRATION_DISABLED, "disabled"))
                .when(limitsService).requireRegistrationEnabled();

        LimitExceededException ex = assertThrows(LimitExceededException.class, () ->
                authService.register(new CreateUserRequest("Иван", "Петров", "user@example.com", "password1")));

        assertEquals(REGISTRATION_DISABLED, ex.getErrorCode());
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectBeforeAnyWorkWhenEmailDomainIsNotAllowed() {
        doThrow(new LimitExceededException(REGISTRATION_DOMAIN_NOT_ALLOWED, "domain"))
                .when(limitsService).requireEmailDomainAllowed("user@example.com");

        LimitExceededException ex = assertThrows(LimitExceededException.class, () ->
                authService.register(new CreateUserRequest("Иван", "Петров", "  User@Example.com ", "password1")));

        assertEquals(REGISTRATION_DOMAIN_NOT_ALLOWED, ex.getErrorCode());
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectBeforeAnyWorkWhenUserLimitIsReached() {
        doThrow(new LimitExceededException(USER_LIMIT_REACHED, "limit"))
                .when(limitsService).requireUserLimitNotReached(any());

        LimitExceededException ex = assertThrows(LimitExceededException.class, () ->
                authService.register(new CreateUserRequest("Иван", "Петров", "user@example.com", "password1")));

        assertEquals(USER_LIMIT_REACHED, ex.getErrorCode());
        verifyNoInteractions(userRepository);
    }
}
