package com.gitlab.tirishin.temly.user.service;

import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest.Action;
import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest.WorkspaceDecision;
import com.gitlab.tirishin.temly.user.entity.AccountStatus;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.AccountClosureFinalizerRepository;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AccountClosureFinalizer {
    private final AccountClosureFinalizerRepository closureRepository;
    private final UserRepository users;

    /** Returns the notification address when the plan changes and access is restored. */
    @Transactional
    public Optional<String> finish(long userId) {
        // Use the same user lock order as regular ownership transfers.
        List<Long> lockedUsers = closureRepository.lockUserRows(userId);
        UserEntity user = users.findById(userId).orElse(null);
        if (user == null || user.getAccountStatus() != AccountStatus.DELETION_PENDING
                || Instant.now().isBefore(user.getDeletionDeadline())) {
            return Optional.empty();
        }

        List<WorkspaceDecision> decisions = closureRepository.findWorkspaceDecisions(userId);
        List<Long> owned = closureRepository.lockOwnedWorkspaceIds(userId);
        if (!planIsValid(new HashSet<>(owned), decisions, lockedUsers)) {
            completeRequest(user, AccountStatus.ACTIVE);
            return Optional.of(user.getEmail());
        }

        for (WorkspaceDecision decision : decisions) {
            if (decision.action() == Action.DELETE) {
                closureRepository.deleteWorkspace(decision.workspaceId());
            } else {
                closureRepository.transferWorkspaceOwnership(
                        decision.workspaceId(), userId, decision.successorUserId());
            }
        }
        closureRepository.deletePersonalWorkspace(userId);
        closureRepository.deleteMemberships(userId);
        closureRepository.deleteLoginAttempts(user.getEmail());
        closureRepository.deleteInvitationsForEmail(user.getEmail());
        closureRepository.revokeInvitationsCreatedBy(userId);
        closureRepository.deleteRefreshTokens(userId);
        closureRepository.deleteUserTokens(userId);
        user.setEmail(null);
        user.setPasswordHash(null);
        completeRequest(user, AccountStatus.CLOSED);
        return Optional.empty();
    }

    private boolean planIsValid(Set<Long> owned, List<WorkspaceDecision> decisions, List<Long> lockedUsers) {
        for (WorkspaceDecision decision : decisions) {
            if (!owned.remove(decision.workspaceId())) {
                return false;
            }
            if (decision.action() == Action.TRANSFER && (!lockedUsers.contains(decision.successorUserId())
                    || !closureRepository.lockActiveWorkspaceMember(
                    decision.workspaceId(), decision.successorUserId()))) {
                return false;
            }
        }
        return owned.isEmpty();
    }

    private void completeRequest(UserEntity user, AccountStatus status) {
        closureRepository.clearRequestData(user.getId());
        user.setCancellationTokenHash(null);
        user.setDeletionDeadline(null);
        user.setAccountStatus(status);
    }
}
