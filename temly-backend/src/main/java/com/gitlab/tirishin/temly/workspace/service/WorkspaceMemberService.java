package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.common.utils.DataMaskingUtils;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.dto.AddMemberRequest;
import com.gitlab.tirishin.temly.workspace.dto.UpdateMemberRoleRequest;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceMemberResponse;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceActivityLogEvent;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceMemberService {

    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceActivityLogService activityLogService;

    /**
     * Получить список всех участников текущей организации
     */
    public List<WorkspaceMemberResponse> getWorkspaceMembers(Long currentUserId, Long workspaceId) {
        // Проверяем, что запрашивающий сам состоит в этом воркспейсе
        WorkspaceMemberEntity caller = findMemberOrThrow(workspaceId, currentUserId);

        if (!caller.getRole().hasPermission(WorkspacePermission.MEMBERS_VIEW)) {
            throw new AccessDeniedException(ACCESS_DENIED, "No permission to view workspace members");
        }

        return workspaceMemberRepository.findAllByWorkspaceId(workspaceId)
                .stream()
                .map(WorkspaceMemberResponse::fromEntity)
                .toList();
    }

    /**
     * Изменить роль участника
     */
    @Transactional
    public WorkspaceMemberResponse updateMemberRole(
            Long currentUserId,
            Long workspaceId,
            Long targetUserId,
            UpdateMemberRoleRequest request
    ) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.MEMBERS_MANAGE);

        // Передача владения и закрытие аккаунта могут повысить участника до владельца.
        userRepository.findByIdForUpdate(targetUserId);
        WorkspaceMemberEntity caller = findMemberOrThrow(workspaceId, currentUserId);

        WorkspaceMemberEntity targetMember = findMemberOrThrow(workspaceId, targetUserId);

        // Владельца нельзя изменить через этот метод
        if (!caller.getRole().canManage(targetMember.getRole())) {
            throw new AccessDeniedException(ACCESS_DENIED, "Cannot modify a member with equal or higher role");
        }

        // Обычный админ не может менять роль другого админа
        if (caller.getRole() == WorkspaceRole.ADMIN && targetMember.getRole() == WorkspaceRole.ADMIN) {
            throw new AccessDeniedException(ACCESS_DENIED, "Admin cannot modify role of another Admin");
        }

        // Нельзя назначить роль, равную своей или выше
        if (!caller.getRole().canAssign(request.role())) {
            throw new AccessDeniedException(ACCESS_DENIED, "Cannot assign a role equal to or higher than your own");
        }

        WorkspaceRole previousRole = targetMember.getRole();
        targetMember.setRole(request.role());
        WorkspaceMemberEntity updated = workspaceMemberRepository.save(targetMember);
        if (previousRole != request.role()) {
            activityLogService.record(
                    workspaceId,
                    currentUserId,
                    WorkspaceActivityEventType.MEMBER_ROLE_CHANGED,
                    WorkspaceActivitySubjectType.MEMBER,
                    targetUserId,
                    roleChangeDetails(targetMember, previousRole, request.role())
            );
        }
        return WorkspaceMemberResponse.fromEntity(updated);
    }

    /**
     * Передача прав владения организацией (Transfer Ownership)
     */
    @Transactional
    public WorkspaceMemberResponse transferOwnership(Long currentUserId, Long workspaceId, Long newOwnerUserId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.WORKSPACE_TRANSFER_OWNERSHIP);

        // Единый порядок для одновременных передач между теми же пользователями.
        userRepository.lockActiveUser(Math.min(currentUserId, newOwnerUserId));
        userRepository.lockActiveUser(Math.max(currentUserId, newOwnerUserId));
        WorkspaceMemberEntity currentOwner = findMemberOrThrow(workspaceId, currentUserId);
        if (currentOwner.getRole() != WorkspaceRole.OWNER) {
            throw new AccessDeniedException(ACCESS_DENIED, "Владение уже передано");
        }

        if (currentOwner.getWorkspace().isPersonal()) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_EDIT_FORBIDDEN,
                    "Cannot transfer ownership of a personal workspace"
            );
        }

        if (currentUserId.equals(newOwnerUserId)) {
            throw new BadRequestException(ACCESS_DENIED, "User is already the owner of this workspace");
        }

        WorkspaceMemberEntity newOwner = findMemberOrThrow(workspaceId, newOwnerUserId);
        WorkspaceRole previousNewOwnerRole = newOwner.getRole();

        currentOwner.setRole(WorkspaceRole.ADMIN);
        newOwner.setRole(WorkspaceRole.OWNER);

        workspaceMemberRepository.save(currentOwner);
        WorkspaceMemberEntity updatedNewOwner = workspaceMemberRepository.save(newOwner);
        activityLogService.recordBatch(List.of(
                new WorkspaceActivityLogEvent(
                        workspaceId,
                        currentUserId,
                        WorkspaceActivityEventType.MEMBER_ROLE_CHANGED,
                        WorkspaceActivitySubjectType.MEMBER,
                        currentUserId,
                        roleChangeDetails(currentOwner, WorkspaceRole.OWNER, WorkspaceRole.ADMIN)
                ),
                new WorkspaceActivityLogEvent(
                        workspaceId,
                        currentUserId,
                        WorkspaceActivityEventType.MEMBER_ROLE_CHANGED,
                        WorkspaceActivitySubjectType.MEMBER,
                        newOwnerUserId,
                        roleChangeDetails(newOwner, previousNewOwnerRole, WorkspaceRole.OWNER)
                )
        ));

        return WorkspaceMemberResponse.fromEntity(updatedNewOwner);
    }

    /**
     * Удалить участника или выйти из воркспейса
     */
    @Transactional
    public void removeMember(Long currentUserId, Long workspaceId, Long targetUserId) {
        userRepository.findByIdForUpdate(targetUserId);
        WorkspaceMemberEntity caller = findMemberOrThrow(workspaceId, currentUserId);
        WorkspaceMemberEntity targetMember = findMemberOrThrow(workspaceId, targetUserId);

        if (targetMember.getRole() == WorkspaceRole.OWNER) {
            throw new BadRequestException(
                    CANNOT_REMOVE_OWNER,
                    "Cannot remove workspace owner"
            );
        }

        boolean isSelfRemoval = currentUserId.equals(targetUserId);

        if (!isSelfRemoval) {
            WorkspaceContextHolder.requirePermission(WorkspacePermission.MEMBERS_MANAGE);

            // Админ не может выгнать другого админа
            if (!caller.getRole().canManage(targetMember.getRole())) {
                throw new AccessDeniedException(ACCESS_DENIED, "Cannot modify a member with equal or higher role");
            }
        }

        activityLogService.record(
                workspaceId,
                currentUserId,
                WorkspaceActivityEventType.MEMBER_REMOVED,
                WorkspaceActivitySubjectType.MEMBER,
                targetUserId,
                Map.of(
                        "name", targetMember.getUser().getFullName() == null ? "" : targetMember.getUser().getFullName(),
                        "role", targetMember.getRole().name()
                )
        );
        workspaceMemberRepository.delete(targetMember);
    }

    private static Map<String, Object> roleChangeDetails(
            WorkspaceMemberEntity member, WorkspaceRole from, WorkspaceRole to
    ) {
        return Map.of(
                "name", Objects.toString(member.getUser().getFullName(), ""),
                "fromRole", from.name(),
                "toRole", to.name()
        );
    }

    private WorkspaceMemberEntity findMemberOrThrow(Long workspaceId, Long userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        MEMBER_NOT_FOUND,
                        String.format("User id=%d is not a member of workspace id=%d", userId, workspaceId)
                ));
    }
}
