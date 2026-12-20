package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.common.utils.DataMaskingUtils;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.mail.SMTPService;
import com.gitlab.tirishin.temly.security.TokenService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.InvitationStatus;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceInvitationEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.invitation.dto.*;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceInvitationRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceInvitationService {

    private final WorkspaceInvitationRepository workspaceInvitationRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceActivityLogService activityLogService;
    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final SMTPService smtpService;
    private final LimitsService limitsService;
    private final LimitsProperties limits;

    @Value("${application.frontend.url:http://localhost}")
    private String frontendUrl;

    @Value("${application.frontend.invitation-path:/invite}")
    private String invitationPath;

    /**
     * Создать приглашение в рабочее пространство
     */
    @Transactional
    public CreateInvitationResponse createInvitation(Long currentUserId, Long workspaceId, CreateInvitationRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.MEMBERS_MANAGE);

        WorkspaceEntity workspace = findWorkspaceOrThrow(workspaceId);
        if (workspace.isPersonal()) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_ADD_MEMBER_FORBIDDEN,
                    "Cannot invite members to personal workspace id=" + workspaceId
            );
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        // Проверяем, не является ли пользователь уже участником воркспейса
        userRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, user.getId())) {
                throw new DuplicateResourceException(
                        MEMBER_ALREADY_EXISTS,
                        "User is already a member of workspace id=" + workspaceId
                );
            }
        });

        // Проверяем, нет ли уже активного приглашения на этот email
        if (workspaceInvitationRepository.existsByWorkspaceIdAndEmailIgnoreCaseAndStatus(
                workspaceId, normalizedEmail, InvitationStatus.PENDING)) {
            throw new DuplicateResourceException(
                    INVITATION_ALREADY_EXISTS,
                    "Pending invitation already exists for email in workspace id=" + workspaceId
            );
        }

        // Бронирование места (Seat Reservation): активные участники + ожидающие инвайты
        long activeMembers = workspaceMemberRepository.countByWorkspaceId(workspaceId);
        long pendingInvites = workspaceInvitationRepository.countByWorkspaceIdAndStatus(workspaceId, InvitationStatus.PENDING);
        limitsService.requireBelow(limits.maxMembersPerWorkspace(), () -> activeMembers + pendingInvites, MEMBER_LIMIT_REACHED);

        // Проверка суточного лимита отправки инвайтов в воркспейсе (защита от спама)
        Instant dayAgo = Instant.now().minus(24, ChronoUnit.HOURS);
        limitsService.requireBelow(
                limits.maxInvitesPerWorkspacePerDay(),
                () -> workspaceInvitationRepository.countByWorkspaceIdAndCreatedAtAfter(workspaceId, dayAgo),
                DAILY_INVITES_LIMIT_REACHED
        );

        // Генерация пары токенов (сырой токен отдаём клиенту, хеш храним в БД)
        TokenService.TokenPair tokenPair = tokenService.generateTokenPair();
        Instant expiresAt = Instant.now().plus(limits.invitationTtlDays(), ChronoUnit.DAYS);

        UserEntity inviter = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "User id=" + currentUserId + " not found"));

        WorkspaceInvitationEntity invitation = WorkspaceInvitationEntity.builder()
                .workspace(workspace)
                .email(normalizedEmail)
                .role(WorkspaceRole.MEMBER)
                .invitedBy(inviter)
                .tokenHash(tokenPair.tokenHash())
                .status(InvitationStatus.PENDING)
                .expiresAt(expiresAt)
                .build();

        WorkspaceInvitationEntity saved = workspaceInvitationRepository.save(invitation);

        // Отправка письма: строго если пользователь зарегистрирован и подтвердил почту
        Optional<UserEntity> existingUserOpt = userRepository.findByEmail(normalizedEmail);
        if (existingUserOpt.isPresent() && existingUserOpt.get().isVerified()) {
            smtpService.sendWorkspaceInviteEmail(
                    existingUserOpt.get(),
                    workspace,
                    inviter,
                    tokenPair.rawToken(),
                    LocaleContextHolder.getLocale()
            );
        }

        String inviteUrl = buildInviteUrl(tokenPair.rawToken());
        return new CreateInvitationResponse(saved.getId(), saved.getEmail(), inviteUrl, saved.getExpiresAt());
    }

    /**
     * Получить список всех ожидающих подтверждения приглашений воркспейса
     */
    public List<WorkspaceInvitationResponse> getPendingInvitations(Long workspaceId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.MEMBERS_MANAGE);

        return workspaceInvitationRepository.findAllByWorkspaceIdAndStatusOrderByCreatedAtDesc(workspaceId, InvitationStatus.PENDING)
                .stream()
                .filter(WorkspaceInvitationEntity::isPendingAndNotExpired)
                .map(WorkspaceInvitationResponse::fromEntity)
                .toList();
    }

    /**
     * Перевыпустить ссылку приглашения (ротация токена и продление TTL, без отправки почты)
     */
    @Transactional
    public ReissueInvitationResponse reissueInvitation(Long workspaceId, Long invitationId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.MEMBERS_MANAGE);

        WorkspaceInvitationEntity invitation = findInvitationOrThrow(workspaceId, invitationId);
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new BadRequestException(INVITATION_NOT_FOUND, "Only pending invitations can be reissued");
        }

        TokenService.TokenPair tokenPair = tokenService.generateTokenPair();
        invitation.setTokenHash(tokenPair.tokenHash());
        invitation.setExpiresAt(Instant.now().plus(limits.invitationTtlDays(), ChronoUnit.DAYS));

        workspaceInvitationRepository.save(invitation);

        String newInviteUrl = buildInviteUrl(tokenPair.rawToken());
        return new ReissueInvitationResponse(newInviteUrl, invitation.getExpiresAt());
    }

    /**
     * Отозвать приглашение (освобождает забронированное место в воркспейсе)
     */
    @Transactional
    public void revokeInvitation(Long workspaceId, Long invitationId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.MEMBERS_MANAGE);

        WorkspaceInvitationEntity invitation = findInvitationOrThrow(workspaceId, invitationId);
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            return;
        }

        invitation.setStatus(InvitationStatus.REVOKED);
        workspaceInvitationRepository.save(invitation);
    }

    /**
     * Публичное превью приглашения для экрана перехода по ссылке
     */
    public InvitationPreviewResponse previewInvitation(String rawToken) {
        WorkspaceInvitationEntity invitation = findValidPendingInviteOrThrow(rawToken);

        return new InvitationPreviewResponse(
                invitation.getWorkspace().getName(),
                invitation.getInvitedBy().getFullName(),
                DataMaskingUtils.maskEmail(invitation.getEmail())
        );
    }

    /**
     * Принять приглашение в воркспейс
     */
    @Transactional
    public void acceptInvitation(Long currentUserId, AcceptInvitationRequest request) {
        WorkspaceInvitationEntity invitation = findValidPendingInviteOrThrow(request.token());
        WorkspaceEntity workspace = invitation.getWorkspace();

        UserEntity currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "User id=" + currentUserId + " not found"));

        // Неподтверждённый аккаунт не принимает приглашения (вход для него тоже закрыт, это вторая проверка)
        if (!currentUser.isVerified()) {
            throw new AccessDeniedException(USER_NOT_VERIFIED, "User id=" + currentUserId + " is not verified");
        }

        // Проверяем, что вошедший пользователь — именно тот, кого приглашали
        if (!currentUser.getEmail().equalsIgnoreCase(invitation.getEmail())) {
            throw new BadRequestException(
                    INVITATION_EMAIL_MISMATCH,
                    "Invitation was issued for email: " + DataMaskingUtils.maskEmail(invitation.getEmail())
            );
        }

        // Если пользователь уже состоит в воркспейсе (например, добавился параллельно), просто закрываем инвайт
        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspace.getId(), currentUser.getId())) {
            invitation.setStatus(InvitationStatus.ACCEPTED);
            workspaceInvitationRepository.save(invitation);
            return;
        }

        // Финальная проверка лимита участников перед добавлением
        limitsService.requireBelow(
                limits.maxMembersPerWorkspace(),
                () -> workspaceMemberRepository.countByWorkspaceId(workspace.getId()),
                MEMBER_LIMIT_REACHED
        );

        WorkspaceMemberEntity newMember = WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(currentUser)
                .role(WorkspaceRole.MEMBER)
                .build();

        workspaceMemberRepository.save(newMember);
        activityLogService.record(
                workspace.getId(),
                currentUserId,
                WorkspaceActivityEventType.MEMBER_ADDED,
                WorkspaceActivitySubjectType.MEMBER,
                currentUser.getId(),
                Map.of("name", currentUser.getFullName() == null ? "" : currentUser.getFullName(), "role", newMember.getRole().name())
        );

        invitation.setStatus(InvitationStatus.ACCEPTED);
        workspaceInvitationRepository.save(invitation);

        log.info("User id={} joined workspace id={} via invitation id={}",
                currentUser.getId(), workspace.getId(), invitation.getId());
    }

    /**
     * Отклонить приглашение
     */
    @Transactional
    public void declineInvitation(Long currentUserId, AcceptInvitationRequest request) {
        WorkspaceInvitationEntity invitation = findValidPendingInviteOrThrow(request.token());

        UserEntity currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND, "User id=" + currentUserId + " not found"));

        if (!currentUser.getEmail().equalsIgnoreCase(invitation.getEmail())) {
            throw new BadRequestException(
                    INVITATION_EMAIL_MISMATCH,
                    "Invitation was issued for email: " + DataMaskingUtils.maskEmail(invitation.getEmail())
            );
        }

        invitation.setStatus(InvitationStatus.DECLINED);
        workspaceInvitationRepository.save(invitation);
    }

    private WorkspaceInvitationEntity findValidPendingInviteOrThrow(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadRequestException(TOKEN_INVALID, "Invitation token is missing");
        }

        String tokenHash = tokenService.hashToken(rawToken);
        WorkspaceInvitationEntity invitation = workspaceInvitationRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ResourceNotFoundException(INVITATION_NOT_FOUND, "Invitation not found"));

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new BadRequestException(INVITATION_NOT_FOUND, "Invitation is no longer active");
        }

        if (invitation.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException(INVITATION_EXPIRED, "Invitation has expired");
        }

        return invitation;
    }

    private WorkspaceInvitationEntity findInvitationOrThrow(Long workspaceId, Long invitationId) {
        return workspaceInvitationRepository.findByIdAndWorkspaceId(invitationId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        INVITATION_NOT_FOUND,
                        String.format("Invitation id=%d not found in workspace id=%d", invitationId, workspaceId)
                ));
    }

    private WorkspaceEntity findWorkspaceOrThrow(Long workspaceId) {
        return workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        WORKSPACE_NOT_FOUND,
                        "Workspace id=" + workspaceId + " not found"
                ));
    }

    private String buildInviteUrl(String rawToken) {
        return UriComponentsBuilder.fromUriString(frontendUrl)
                .path(invitationPath)
                .queryParam("token", rawToken)
                .toUriString();
    }
}
