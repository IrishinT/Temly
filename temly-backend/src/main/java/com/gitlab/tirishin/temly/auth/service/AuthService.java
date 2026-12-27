package com.gitlab.tirishin.temly.auth.service;

import com.gitlab.tirishin.temly.auth.dto.AuthResponse;
import com.gitlab.tirishin.temly.auth.dto.AuthenticateUserRequest;
import com.gitlab.tirishin.temly.auth.dto.CreateUserRequest;
import com.gitlab.tirishin.temly.auth.dto.ForgotPasswordRequest;
import com.gitlab.tirishin.temly.auth.dto.ForgotPasswordResponse;
import com.gitlab.tirishin.temly.auth.dto.RegisterResponse;
import com.gitlab.tirishin.temly.auth.dto.ResendVerificationRequest;
import com.gitlab.tirishin.temly.auth.dto.ResendVerificationResponse;
import com.gitlab.tirishin.temly.auth.dto.ResetPasswordRequest;
import com.gitlab.tirishin.temly.common.utils.DataMaskingUtils;
import com.gitlab.tirishin.temly.user.dto.ChangePasswordRequest;
import com.gitlab.tirishin.temly.auth.dto.VerifyEmailRequest;
import com.gitlab.tirishin.temly.auth.entity.RefreshTokenEntity;
import com.gitlab.tirishin.temly.auth.entity.TokenType;
import com.gitlab.tirishin.temly.auth.entity.UserTokenEntity;
import com.gitlab.tirishin.temly.auth.repo.RefreshTokenRepository;
import com.gitlab.tirishin.temly.auth.repo.UserTokenRepository;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.common.exception.RateLimitException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.mail.SMTPService;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.security.TokenService;
import com.gitlab.tirishin.temly.user.dto.UserProfileResponse;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
// TODO: Рассмотреть явное объявление транзакций на уровне методов, поскольку большинство операций сервиса изменяют данные.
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
    private final LoginAttemptService loginAttemptService;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final TransactionTemplate transactionTemplate;

    @Value("${application.security.tokens.email-verification-ttl-hours:24}")
    private long emailVerificationTtlHours;

    @Value("${application.security.refresh-token.expiration-days:30}")
    private long refreshTokenExpirationDays;

    @Value("${application.security.refresh-token.max-sessions-per-user:10}")
    private int maxSessionsPerUser;

    @Value("${application.security.tokens.password-reset-ttl-minutes:30}")
    private long passwordResetTtlMinutes;

    @Value("${application.security.cooldown.base-seconds:30}")
    private long cooldownBaseSeconds;

    @Value("${application.security.cooldown.max-seconds:300}")
    private long cooldownMaxSeconds;

    @Value("${application.security.cooldown.window-minutes:60}")
    private long cooldownWindowMinutes;

    public record AuthSessionResult(AuthResponse authResponse, String rawRefreshToken) {}

    /**
     * Регистрация: создает аккаунт, генерирует токен и отправляет письмо
     */
    @Transactional
    public RegisterResponse register(CreateUserRequest request) {
        limitsService.requireRegistrationEnabled();

        // TODO: Централизовать нормализацию email и использовать Locale.ROOT во всех сценариях работы с адресами электронной почты.
        String normalizedEmail = request.email().trim().toLowerCase();
        limitsService.requireEmailDomainAllowed(normalizedEmail);
        // TODO: Обеспечить соблюдение глобального лимита пользователей при параллельной регистрации.
        limitsService.requireBelow(limits.maxUsers(), userRepository::countOpenAccounts, USER_LIMIT_REACHED);

        // TODO: Проверить обработку нарушения уникальности email при параллельных запросах на регистрацию.
        // Email остаётся занятым до окончательного закрытия аккаунта, включая период ожидания удаления.
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException(USER_ALREADY_EXISTS, "Email tried: " + DataMaskingUtils.maskEmail(normalizedEmail));
        }

        UserEntity user = UserEntity.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().trim().replaceAll("\\s+", " "))
                .lastName(request.lastName().trim().replaceAll("\\s+", " "))
                .isVerified(false)
                .build();
        UserEntity savedUser = userRepository.save(user);

        // Создаем личное пространство
        // TODO: Делегировать создание личного рабочего пространства
        //  и назначение владельца сервису рабочих пространств.
        WorkspaceEntity personalWorkspace = WorkspaceEntity.builder()
                .name("Personal")
                .isPersonal(true)
                .preventClientDelete(false)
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
        // TODO: Инициировать отправку письма только после успешного завершения транзакции, чтобы не отправлять недействительные ссылки.
        emailService.sendVerificationEmail(savedUser, tokenPair.rawToken(), LocaleContextHolder.getLocale());

        return new RegisterResponse(savedUser.getId(), savedUser.getEmail(), "Registration successful. Please verify your email.");
    }

    /**
     * Подтверждение почты по токену + автологин (выпуск сессии)
     */
    @Transactional
    public AuthSessionResult verifyEmail(VerifyEmailRequest request) {
        String tokenHash = tokenService.hashToken(request.token());

        /*
          Блокирует владельца токена, чтобы исключить одновременное
          изменение состояния аккаунта другими операциями.
          После получения блокировки повторно загружает токен.
         */
        UserTokenEntity userToken = findTokenAfterLockingOwner(tokenHash, TokenType.EMAIL_VERIFICATION);

        if (userToken.getExpiresAt().isBefore(Instant.now())) {
            // TODO: Убрать удаление просроченного токена перед выбрасыванием
            //  исключения, поскольку транзакция откатывается.
            //  Очистку просроченных токенов выполняет фоновая задача.
            userTokenRepository.delete(userToken);
            throw new BadRequestException(TOKEN_EXPIRED, "Verification token has expired");
        }

        UserEntity user = userToken.getUser();
        requireActiveTokenOwner(user);

        // TODO: Запретить повторное подтверждение уже подтверждённого аккаунта
        //  и удалить все его токены подтверждения после успешной верификации.
        user.setVerified(true);
        userRepository.save(user);

        // Удаляем использованный токен
        userTokenRepository.delete(userToken);

        // TODO: Использовать startSession() вместо дублирования логики создания авторизованной сессии.
        // Создаем первую сессию пользователя (Refresh Token)
        TokenService.TokenPair refreshPair = tokenService.generateTokenPair();
        RefreshTokenEntity refreshTokenEntity = RefreshTokenEntity.builder()
                .user(user)
                .tokenHash(refreshPair.tokenHash())
                .expiresAt(Instant.now().plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .build();
        refreshTokenRepository.save(refreshTokenEntity);
        enforceSessionLimit(user.getId());

        Long defaultWorkspaceId = workspaceMemberRepository.findAllByUserId(user.getId())
                .stream()
                .findFirst()
                .map(member -> member.getWorkspace().getId())
                .orElse(null);

        String accessToken = jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
        AuthResponse authResponse = new AuthResponse(accessToken, user.getId(), user.getEmail(), defaultWorkspaceId);

        return new AuthSessionResult(authResponse, refreshPair.rawToken());
    }

    /**
     * Повторная отправка письма с подтверждением.
     * Защита от перечисления: ответ одной формы для любого email (аккаунт есть или нет, подтвержден или нет).
     * Возвращает, через сколько секунд можно отправить письмо снова.
     */
    @Transactional
    public ResendVerificationResponse resendVerification(ResendVerificationRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        // Блокировка строки пользователя: параллельные запросы выполняются по очереди
        UserEntity user = userRepository.findByEmailForUpdate(normalizedEmail)
                .orElse(null);

        // Если пользователя нет или он подтвержден - письмо не отправляем, ответ такой же
        if (user == null || !user.isActive() || user.isVerified()) {
            return new ResendVerificationResponse(cooldownBaseSeconds);
        }

        long recentAttempts = userTokenRepository.countByUserIdAndTypeAndCreatedAtAfter(
                user.getId(),
                TokenType.EMAIL_VERIFICATION,
                Instant.now().minus(cooldownWindowMinutes, ChronoUnit.MINUTES)
        );

        // Проверяем кулдаун по последнему токену
        userTokenRepository.findLatestCreatedAtByUserIdAndType(user.getId(), TokenType.EMAIL_VERIFICATION)
                .ifPresent(lastCreatedAt -> checkCooldown(recentAttempts, lastCreatedAt));

        // Генерируем новый токен
        TokenService.TokenPair tokenPair = tokenService.generateTokenPair();
        UserTokenEntity verificationToken = UserTokenEntity.builder()
                .user(user)
                .tokenHash(tokenPair.tokenHash())
                .type(TokenType.EMAIL_VERIFICATION)
                .expiresAt(Instant.now().plus(emailVerificationTtlHours, ChronoUnit.HOURS))
                .build();
        userTokenRepository.save(verificationToken);

        // TODO: Инициировать отправку письма после успешного завершения транзакции.
        emailService.sendVerificationEmail(user, tokenPair.rawToken(), LocaleContextHolder.getLocale());

        // Следующая отправка - после кулдауна с учетом только что созданной попытки
        return new ResendVerificationResponse(calculateCooldown(recentAttempts + 1));
    }

    /**
     * Проверка кулдауна: при попытке раньше срока бросает RateLimitException с остатком времени
     */
    private void checkCooldown(long recentAttempts, Instant lastCreatedAt) {
        long cooldown = calculateCooldown(recentAttempts);
        long secondsSinceLast = java.time.Duration.between(lastCreatedAt, Instant.now()).toSeconds();

        if (secondsSinceLast < cooldown) {
            long remainingSeconds = cooldown - secondsSinceLast;
            throw new RateLimitException(
                    TOO_MANY_REQUESTS,
                    remainingSeconds,
                    "Cooldown active. Retry after " + remainingSeconds + " seconds"
            );
        }
    }

    /**
     * Расчет экспоненциального кулдауна на основе параметров из конфигурации:
     * cooldown = min(maxSeconds, baseSeconds * 2^(attempts - 1))
     */
    private long calculateCooldown(long recentAttempts) {
        // 0 или 1 попытка - базовое значение.
        // Иначе удваивание, пока <= maxSeconds.
        long calculatedCooldown = (recentAttempts <= 1)
                ? cooldownBaseSeconds
                : cooldownBaseSeconds * (1L << Math.min(recentAttempts - 1, 30));

        return Math.min(calculatedCooldown, cooldownMaxSeconds);
    }

    /**
     * Аутентификация в системе.
     * Метод выполняется без общей транзакции: счетчик неудачных попыток пишется в собственных
     * транзакциях и не теряется при ошибке входа, а соединение с БД не удерживается на время проверки пароля.
     * Сессия создаётся в отдельной транзакции после повторной проверки аккаунта.
     */
    // Не открываем общую транзакцию, чтобы не откатывать запись
    // неудачных попыток входа и не удерживать соединение с БД во время проверки пароля.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public AuthSessionResult login(AuthenticateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        // Пока email заблокирован, вход отклоняется даже с верным паролем
        loginAttemptService.checkNotLocked(normalizedEmail);

        SecurityUser principal;
        try {
            // Проверка пароля и флага isEnabled() через Spring Security
            principal = (SecurityUser) authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            ).getPrincipal();
        } catch (BadCredentialsException e) {
            // Сохраняем неудачную попытку независимо от результата входа.
            loginAttemptService.recordFailure(normalizedEmail);
            throw e;
        }

        loginAttemptService.reset(normalizedEmail);

        // Открываем транзакцию только для повторной проверки состояния аккаунта и создания сессии.
        return transactionTemplate.execute(status -> {
            // Блокируем аккаунт, чтобы его состояние не изменилось во время создания сессии.
            UserEntity user = userRepository.findByEmailForUpdate(normalizedEmail)
                    .filter(UserEntity::isActive)
                    // После проверки пароля аккаунт мог быть удалён,
                    // создан заново или его пароль мог измениться.
                    // Убеждаемся, что результат аутентификации ещё актуален.
                    .filter(account -> account.getId().equals(principal.getId())
                            && account.getTokenVersion() == principal.getTokenVersion())
                    .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
            return startSession(user);
        });
    }

    /**
     * Смена пароля авторизованным пользователем (из ЛК).
     * Версия токенов растёт, все прежние сессии отзываются. Взамен выдается новая сессия,
     * чтобы текущее устройство не разлогинилось.
     */
    @Transactional
    public AuthSessionResult changePassword(Long userId, ChangePasswordRequest request) {
        UserEntity user = userRepository.lockActiveUser(userId);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException(PASSWORD_MISMATCH, "Incorrect current password");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException(PASSWORD_SAME_AS_OLD, "New password cannot be the same as the old password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));

        // Отзываем ранее выданные access-токены через изменение версии,
        // а refresh-токены — через удаление их записей из БД.
        user.bumpTokenVersion();
        userRepository.save(user);

        refreshTokenRepository.deleteAllByUserId(user.getId());
        return startSession(user);
    }

    /**
     * Лимит сессий на пользователя: при превышении удаляются самые старые
     */
    // Вызывается внутри транзакции с заблокированной строкой
    // пользователя, чтобы параллельное создание сессий
    // не приводило к превышению установленного лимита.
    private void enforceSessionLimit(Long userId) {
        List<RefreshTokenEntity> sessions = refreshTokenRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        if (sessions.size() > maxSessionsPerUser) {
            refreshTokenRepository.deleteAll(sessions.subList(maxSessionsPerUser, sessions.size()));
        }
    }

    /**
     * Создание сессии после успешной проверки пароля (Refresh Token и Access Token)
     */
    private AuthSessionResult startSession(UserEntity user) {
        requireActiveTokenOwner(user);

        // Создание сессии пользователя
        TokenService.TokenPair refreshPair = tokenService.generateTokenPair();
        RefreshTokenEntity refreshTokenEntity = RefreshTokenEntity.builder()
                .user(user)
                .tokenHash(refreshPair.tokenHash())
                .expiresAt(Instant.now().plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .build();
        refreshTokenRepository.save(refreshTokenEntity);
        enforceSessionLimit(user.getId());

        // TODO: Вынести определение рабочего пространства по умолчанию
        //  в отдельный метод и получать только необходимый идентификатор.
        //  Проверить порядок выбора рабочего пространства.
        Long defaultWorkspaceId = workspaceMemberRepository.findAllByUserId(user.getId())
                .stream()
                .findFirst()
                .map(member -> member.getWorkspace().getId())
                .orElse(null);

        String accessToken = jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
        AuthResponse authResponse = new AuthResponse(accessToken, user.getId(), user.getEmail(), defaultWorkspaceId);

        return new AuthSessionResult(authResponse, refreshPair.rawToken());
    }

    /**
     * Обновление пары токенов.
     * Старый refresh токен удаляется, взамен создается абсолютно новый.
     */
    @Transactional
    public AuthSessionResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new BadRequestException(TOKEN_INVALID, "Invalid token");
        }

        String tokenHash = tokenService.hashToken(rawRefreshToken);
        // Строка блокируется: параллельный refresh дождется окончания этого и получит TOKEN_INVALID
        lockTokenOwner(refreshTokenRepository.findOwnerId(tokenHash));
        RefreshTokenEntity session = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new BadRequestException(TOKEN_INVALID, "Invalid token"));

        if (session.getExpiresAt().isBefore(Instant.now())) {
            // TODO: Убрать удаление просроченного токена перед выбрасыванием
            //  исключения, поскольку транзакция откатывается.
            //  Очистку просроченных токенов выполняет фоновая задача.
            refreshTokenRepository.delete(session);
            throw new BadRequestException(TOKEN_EXPIRED, "Session has expired. Please log in again.");
        }

        UserEntity user = session.getUser();
        requireActiveTokenOwner(user);

        // Удаляем использованный Refresh Token
        refreshTokenRepository.delete(session);

        // Создаем новый Refresh Token
        // TODO: Вынести общую логику выпуска пары токенов, используемую при создании и обновлении сессии.
        TokenService.TokenPair newRefreshPair = tokenService.generateTokenPair();
        RefreshTokenEntity newSession = RefreshTokenEntity.builder()
                .user(user)
                .tokenHash(newRefreshPair.tokenHash())
                .expiresAt(Instant.now().plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .build();
        refreshTokenRepository.save(newSession);

        Long defaultWorkspaceId = workspaceMemberRepository.findAllByUserId(user.getId())
                .stream()
                .findFirst()
                .map(member -> member.getWorkspace().getId())
                .orElse(null);

        String newAccessToken = jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
        AuthResponse authResponse = new AuthResponse(newAccessToken, user.getId(), user.getEmail(), defaultWorkspaceId);

        return new AuthSessionResult(authResponse, newRefreshPair.rawToken());
    }

    /**
     * Завершение сессии: удаление Refresh токена из БД.
     */
    // TODO: Проверить корректность завершения сессии при одновременном обновлении refresh-токена.
    @Transactional
    public void logout(String rawRefreshToken) {
        // Завершаем только текущую сессию. Уже выданный access-токен действует до истечения срока.
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String tokenHash = tokenService.hashToken(rawRefreshToken);
            refreshTokenRepository.deleteByTokenHash(tokenHash);
        }
    }

    /**
     * Запрос ссылки на сброс пароля.
     * Защита от перечисления: ответ одной формы для любого email. Пока действует кулдаун, письмо не отправляем,
     * а действующие ссылки не трогаем. Возвращает, через сколько секунд можно запросить ссылку снова.
     */
    // TODO: Унифицировать механизм ограничения частоты запросов для подтверждения email и восстановления пароля.
    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        // Блокировка строки пользователя: параллельные запросы выполняются по очереди
        UserEntity user = userRepository.findByEmailForUpdate(normalizedEmail).orElse(null);
        if (user == null || !user.isActive()) {
            return new ForgotPasswordResponse(cooldownBaseSeconds);
        }

        long recentAttempts = userTokenRepository.countByUserIdAndTypeAndCreatedAtAfter(
                user.getId(),
                TokenType.PASSWORD_RESET,
                Instant.now().minus(cooldownWindowMinutes, ChronoUnit.MINUTES)
        );

        Optional<Instant> lastCreatedAt = userTokenRepository.findLatestCreatedAtByUserIdAndType(
                user.getId(), TokenType.PASSWORD_RESET);

        if (lastCreatedAt.isPresent()) {
            long cooldown = calculateCooldown(recentAttempts);
            long secondsSinceLast = Duration.between(lastCreatedAt.get(), Instant.now()).toSeconds();
            if (secondsSinceLast < cooldown) {
                return new ForgotPasswordResponse(cooldown - secondsSinceLast);
            }
        }

        // После истечения КД прежние ссылки помечаются как истёкшие
        userTokenRepository.expireAllByUserIdAndType(user.getId(), TokenType.PASSWORD_RESET, Instant.now());

        TokenService.TokenPair tokenPair = tokenService.generateTokenPair();
        UserTokenEntity resetToken = UserTokenEntity.builder()
                .user(user)
                .tokenHash(tokenPair.tokenHash())
                .type(TokenType.PASSWORD_RESET)
                .expiresAt(Instant.now().plus(passwordResetTtlMinutes, ChronoUnit.MINUTES))
                .build();
        userTokenRepository.save(resetToken);

        // TODO: Инициировать отправку письма после успешного завершения транзакции.
        emailService.sendPasswordResetEmail(user, tokenPair.rawToken(), LocaleContextHolder.getLocale());

        // Следующий запрос только после кулдауна с учетом только что созданной попытки
        return new ForgotPasswordResponse(calculateCooldown(recentAttempts + 1));
    }

    /**
     * Установка нового пароля по токену из письма.
     * Отзывает ВСЕ активные сессии пользователя на всех устройствах.
     */
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = tokenService.hashToken(request.token());

        UserTokenEntity userToken = findTokenAfterLockingOwner(tokenHash, TokenType.PASSWORD_RESET);

        if (userToken.getExpiresAt().isBefore(Instant.now())) {
            // TODO: Убрать удаление просроченного токена перед выбрасыванием
            //  исключения, поскольку транзакция откатывается.
            //  Очистку просроченных токенов выполняет фоновая задача.
            userTokenRepository.delete(userToken);
            throw new BadRequestException(TOKEN_EXPIRED, "Password reset token has expired");
        }

        UserEntity user = userToken.getUser();
        requireActiveTokenOwner(user);
        // TODO: Вынести общую логику изменения пароля и отзыва сессий для changePassword() и resetPassword().
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.bumpTokenVersion();
        userRepository.save(user);

        // Удаляем использованный токен
        userTokenRepository.delete(userToken);

        // Отзываем все активные refresh-токены (сессии) пользователя
        refreshTokenRepository.deleteAllByUserId(user.getId());
    }

    private static void requireActiveTokenOwner(UserEntity user) {
        if (!user.isActive()) {
            throw new BadRequestException(TOKEN_INVALID, "Invalid token");
        }
    }

    private void lockTokenOwner(Optional<Long> ownerId) {
        ownerId.flatMap(userRepository::findByIdForUpdate).filter(UserEntity::isActive)
                .orElseThrow(() -> new BadRequestException(TOKEN_INVALID, "Invalid token"));
    }

    private UserTokenEntity findTokenAfterLockingOwner(String hash, TokenType type) {
        lockTokenOwner(userTokenRepository.findOwnerId(hash, type));
        return userTokenRepository.findByTokenHashAndType(hash, type)
                .orElseThrow(() -> new BadRequestException(TOKEN_INVALID, "Invalid token"));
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
