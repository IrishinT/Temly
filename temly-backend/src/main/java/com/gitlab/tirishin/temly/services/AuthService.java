package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.*;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.exceptions.DuplicateResourceException;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.user.*;
import com.gitlab.tirishin.temly.repo.RefreshTokenRepository;
import com.gitlab.tirishin.temly.repo.UserRepository;
import com.gitlab.tirishin.temly.repo.UserTokenRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserTokenRepository userTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final SMTPService emailService;

    @Value("${application.security.tokens.email-verification-ttl-hours:24}")
    private long emailVerificationTtlHours;

    @Value("${application.security.refresh-token.expiration-days:30}")
    private long refreshTokenExpirationDays;

    public record AuthSessionResult(AuthResponse authResponse, String rawRefreshToken) {}

    /**
     * Регистрация: создает аккаунт, генерирует токен и отправляет письмо
     */
    @Transactional
    public RegisterResponse register(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException(USER_ALREADY_EXISTS, "Email tried: " + normalizedEmail);
        }

        UserEntity user = UserEntity.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .isVerified(false)
                .build();
        UserEntity savedUser = userRepository.save(user);

        // Создаем личное пространство
        WorkspaceEntity personalWorkspace = WorkspaceEntity.builder()
                .name("Personal")
                .isPersonal(true)
                .build();
        WorkspaceEntity savedWorkspace = workspaceRepository.save(personalWorkspace);

        WorkspaceMemberEntity membership = WorkspaceMemberEntity.builder()
                .workspace(savedWorkspace)
                .user(savedUser)
                .role(WorkspaceRole.OWNER)
                .build();
        workspaceMemberRepository.save(membership);

        // Генерация токена подтверждения
        TokenService.TokenPair tokenPair = tokenService.generateTokenPair();
        UserTokenEntity verificationToken = UserTokenEntity.builder()
                .user(savedUser)
                .tokenHash(tokenPair.tokenHash())
                .type(TokenType.EMAIL_VERIFICATION)
                .expiresAt(Instant.now().plus(emailVerificationTtlHours, ChronoUnit.HOURS))
                .build();
        userTokenRepository.save(verificationToken);

        // Отправка письма в фоне
        emailService.sendVerificationEmail(savedUser.getEmail(), savedUser.getFirstName(), tokenPair.rawToken());

        return new RegisterResponse(savedUser.getId(), savedUser.getEmail(), "Registration successful. Please verify your email.");
    }

    /**
     * Подтверждение почты по токену + автологин (выпуск сессии)
     */
    @Transactional
    public AuthSessionResult verifyEmail(VerifyEmailRequest request) {
        String tokenHash = tokenService.hashToken(request.token());

        UserTokenEntity userToken = userTokenRepository.findByTokenHashAndType(tokenHash, TokenType.EMAIL_VERIFICATION)
                .orElseThrow(() -> new BadRequestException(TOKEN_INVALID, "Invalid verification token"));

        if (userToken.getExpiresAt().isBefore(Instant.now())) {
            userTokenRepository.delete(userToken);
            throw new BadRequestException(TOKEN_EXPIRED, "Verification token has expired");
        }

        UserEntity user = userToken.getUser();
        user.setVerified(true);
        userRepository.save(user);

        // Удаляем использованный токен
        userTokenRepository.delete(userToken);

        // Создаем первую сессию пользователя (Refresh Token)
        TokenService.TokenPair refreshPair = tokenService.generateTokenPair();
        RefreshTokenEntity refreshTokenEntity = RefreshTokenEntity.builder()
                .user(user)
                .tokenHash(refreshPair.tokenHash())
                .expiresAt(Instant.now().plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .build();
        refreshTokenRepository.save(refreshTokenEntity);

        Long defaultWorkspaceId = workspaceMemberRepository.findAllByUserId(user.getId())
                .stream()
                .findFirst()
                .map(member -> member.getWorkspace().getId())
                .orElse(null);

        String accessToken = jwtService.generateToken(user.getId(), user.getEmail());
        AuthResponse authResponse = new AuthResponse(accessToken, user.getId(), user.getEmail(), defaultWorkspaceId);

        return new AuthSessionResult(authResponse, refreshPair.rawToken());
    }

    /**
     * Повторная отправка письма с подтверждением.
     * Защита от перечисления: метод всегда завершается успешно (200 OK).
     */
    @Transactional
    public void resendVerification(ResendVerificationRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        userRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            // Если аккаунт уже подтвержден
            if (user.isVerified()) {
                return;
            }

            // Удаляем старый токен верификации
            userTokenRepository.deleteAllByUserIdAndType(user.getId(), TokenType.EMAIL_VERIFICATION);

            // Генерируем новый токен
            TokenService.TokenPair tokenPair = tokenService.generateTokenPair();
            UserTokenEntity verificationToken = UserTokenEntity.builder()
                    .user(user)
                    .tokenHash(tokenPair.tokenHash())
                    .type(TokenType.EMAIL_VERIFICATION)
                    .expiresAt(Instant.now().plus(emailVerificationTtlHours, java.time.temporal.ChronoUnit.HOURS))
                    .build();
            userTokenRepository.save(verificationToken);

            emailService.sendVerificationEmail(user.getEmail(), user.getFirstName(), tokenPair.rawToken());
        });
    }

    /**
     * Аутентификация в системе
     */
    public AuthResponse login(AuthenticateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "Email tried: " + normalizedEmail));

        Long defaultWorkspaceId = workspaceMemberRepository.findAllByUserId(user.getId())
                .stream()
                .findFirst()
                .map(member -> member.getWorkspace().getId())
                .orElse(null);

        String token = jwtService.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(token, user.getId(), user.getEmail(), defaultWorkspaceId);
    }

    /**
     * Получить данные профиля текущего пользователя
     */
    public UserProfileResponse getCurrentUserProfile(Long userId) {
        return userRepository.findById(userId)
                .map(UserProfileResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "User not found with id: " + userId));
    }
}