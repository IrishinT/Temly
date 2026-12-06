package com.gitlab.tirishin.temly.user.service;

import com.gitlab.tirishin.temly.auth.entity.TokenType;
import com.gitlab.tirishin.temly.auth.repo.RefreshTokenRepository;
import com.gitlab.tirishin.temly.auth.repo.UserTokenRepository;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.mail.ClosureWorkspaceDecision;
import com.gitlab.tirishin.temly.mail.SMTPService;
import com.gitlab.tirishin.temly.security.TokenService;
import com.gitlab.tirishin.temly.timer.service.TimerService;
import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest;
import com.gitlab.tirishin.temly.user.entity.AccountStatus;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.AccountClosureRequestRepository;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
public class AccountClosureService {
    private final UserRepository users;
    private final WorkspaceMemberRepository members;
    private final TokenService tokens;
    private final RefreshTokenRepository sessions;
    private final UserTokenRepository userTokens;
    private final TimerService timers;
    private final AccountClosureRequestRepository closureRequests;
    private final SMTPService mail;
    private final TransactionTemplate transactions;

    @Value("${application.account-closure.grace-period:7d}")
    private Duration gracePeriod;

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Instant request(Long userId, AccountClosureRequest request, Locale locale) {
        TokenService.TokenPair token = tokens.generateTokenPair();
        ClosureRequestContext closureContext = transactions.execute(status -> {
            UserEntity user = users.findByIdForUpdate(userId).orElseThrow();
            if (user.getAccountStatus() != AccountStatus.DELETION_PENDING) {
                requireActiveAndValidate(user, request);
                reserveDelivery(userId, token.tokenHash());
                return new ClosureRequestContext(user, buildClosureEmailDetails(userId, request));
            }
            return new ClosureRequestContext(user, null);
        });
        UserEntity recipient = closureContext.user();
        if (recipient.getAccountStatus() == AccountStatus.DELETION_PENDING) {
            return recipient.getDeletionDeadline();
        }
        Instant requestedAt = Instant.now();
        Instant deletionDeadline = requestedAt.plus(gracePeriod);
        try {
            ClosureEmailDetails emailDetails = closureContext.emailDetails();
            mail.sendClosureCancellation(recipient, token.rawToken(), deletionDeadline,
                    emailDetails.workspaceDecisions(), locale);
            return transactions.execute(status -> beginClosure(
                    userId, request, token, recipient.getTokenVersion(), requestedAt, deletionDeadline));
        } catch (RuntimeException failure) {
            releaseDelivery(userId, token.tokenHash());
            throw failure;
        }
    }

    private void reserveDelivery(Long userId, String hash) {
        if (!closureRequests.reserveMailDelivery(userId, hash)) {
            throw new DuplicateResourceException(CLOSURE_REQUEST_IN_PROGRESS);
        }
    }

    private int releaseDelivery(Long userId, String hash) {
        return closureRequests.releaseMailDelivery(userId, hash);
    }

    private Instant beginClosure(
            Long userId,
            AccountClosureRequest request,
            TokenService.TokenPair token,
            long version,
            Instant requestedAt,
            Instant deletionDeadline
    ) {
        UserEntity user = users.findByIdForUpdate(userId).orElseThrow();
        if (releaseDelivery(userId, token.tokenHash()) == 0) {
            throw new DuplicateResourceException(CLOSURE_REQUEST_IN_PROGRESS);
        }
        if (user.getAccountStatus() == AccountStatus.DELETION_PENDING) {
            return user.getDeletionDeadline();
        }
        if (user.getTokenVersion() != version) {
            throw new BadRequestException(INVALID_PARAMETER, "Session has changed; please retry the request");
        }
        requireActiveAndValidate(user, request);
        for (var decision : request.workspaces()) {
            closureRequests.saveWorkspaceDecision(userId, decision);
        }
        timers.stopForAccountClosure(userId, requestedAt);
        user.setAccountStatus(AccountStatus.DELETION_PENDING);
        user.setDeletionDeadline(deletionDeadline);
        user.setCancellationTokenHash(token.tokenHash());
        user.bumpTokenVersion();
        sessions.deleteAllByUserId(userId);
        for (TokenType type : TokenType.values()) {
            userTokens.deleteAllByUserIdAndType(userId, type);
        }
        return user.getDeletionDeadline();
    }

    private void requireActiveAndValidate(UserEntity user, AccountClosureRequest request) {
        if (!user.isActive()) {
            throw new BadRequestException(INVALID_PARAMETER, "Account is closed");
        }
        Long userId = user.getId();
        var remaining = new HashSet<Long>();
        for (var member : members.findAllByUserId(userId)) {
            if (member.getRole() == WorkspaceRole.OWNER && !member.getWorkspace().isPersonal()) {
                remaining.add(member.getWorkspace().getId());
            }
        }
        for (var decision : request.workspaces()) {
            if (!remaining.remove(decision.workspaceId())) {
                throw new BadRequestException(INVALID_PARAMETER, "Workspace decision is unexpected or duplicated");
            }
            Long successor = decision.successorUserId();
            if (decision.action() == AccountClosureRequest.Action.TRANSFER) {
                if (successor == null || successor.equals(userId) || members
                        .findByWorkspaceIdAndUserId(decision.workspaceId(), successor)
                        .filter(member -> member.getUser().isActive()).isEmpty()) {
                    throw new BadRequestException(INVALID_PARAMETER, "Select an active workspace member");
                }
            } else if (successor != null) {
                throw new BadRequestException(INVALID_PARAMETER, "A successor must not be specified when deleting a workspace");
            }
        }
        if (!remaining.isEmpty()) {
            throw new BadRequestException(INVALID_PARAMETER, "A decision is required for every owned workspace");
        }
    }

    private ClosureEmailDetails buildClosureEmailDetails(Long userId, AccountClosureRequest request) {
        List<WorkspaceMemberEntity> memberships = members.findAllByUserId(userId);
        Map<Long, WorkspaceMemberEntity> membershipsByWorkspaceId = memberships.stream()
                .collect(Collectors.toMap(member -> member.getWorkspace().getId(), Function.identity()));
        List<ClosureWorkspaceDecision> decisions = new ArrayList<>();
        for (var decision : request.workspaces()) {
            WorkspaceMemberEntity ownerMembership = membershipsByWorkspaceId.get(decision.workspaceId());
            String successorName = null;
            if (decision.action() == AccountClosureRequest.Action.TRANSFER) {
                successorName = members.findByWorkspaceIdAndUserId(decision.workspaceId(), decision.successorUserId())
                        .map(member -> member.getUser().getFullName())
                        .orElse(null);
            }
            decisions.add(new ClosureWorkspaceDecision(
                    ownerMembership.getWorkspace().getName(), decision.action(), successorName));
        }
        return new ClosureEmailDetails(List.copyOf(decisions));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void cancel(String token, Locale locale) {
        CancelledClosure cancelled = transactions.execute(status -> {
            UserEntity user = users.findByCancellationTokenHash(tokens.hashToken(token))
                    .orElseThrow(() -> new BadRequestException(TOKEN_INVALID, "Invalid cancellation token"));
            if (user.getAccountStatus() != AccountStatus.DELETION_PENDING ||
                    !Instant.now().isBefore(user.getDeletionDeadline())) {
                throw new BadRequestException(TOKEN_EXPIRED, "Account closure cancellation period has expired");
            }
            closureRequests.deleteWorkspaceDecisions(user.getId());
            user.setCancellationTokenHash(null);
            user.setDeletionDeadline(null);
            user.setAccountStatus(AccountStatus.ACTIVE);
            return new CancelledClosure(user.getId(), user.getEmail());
        });
        mail.sendClosureCancelled(cancelled.userId(), cancelled.email(), locale);
    }

    private record CancelledClosure(long userId, String email) {}

    private record ClosureRequestContext(UserEntity user, ClosureEmailDetails emailDetails) {}

    private record ClosureEmailDetails(List<ClosureWorkspaceDecision> workspaceDecisions) {}
}
