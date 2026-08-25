package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.UserEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.exceptions.AccessDeniedException;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.exceptions.DuplicateResourceException;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.dto.member.AddMemberRequest;
import com.gitlab.tirishin.temly.models.dto.member.UpdateMemberRoleRequest;
import com.gitlab.tirishin.temly.models.dto.member.WorkspaceMemberResponse;
import com.gitlab.tirishin.temly.repo.UserRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceMemberService {

    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    /**
     * Прямое добавление участника в организацию по email
     */
    @Transactional
    public WorkspaceMemberResponse addMember(Long currentUserId, Long workspaceId, AddMemberRequest request) {
        WorkspaceMemberEntity caller = findMemberOrThrow(workspaceId, currentUserId);
        validateCanManageMembers(caller.getRole());

        WorkspaceEntity workspace = caller.getWorkspace();
        if (workspace.isPersonal()) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_ADD_MEMBER_FORBIDDEN,
                    "Cannot add members to personal workspace id=" + workspaceId
            );
        }

        if (request.role() == WorkspaceRole.OWNER) {
            throw new BadRequestException(
                    ACCESS_DENIED,
                    "Cannot assign OWNER role during invitation"
            );
        }

        String normalizedEmail = request.email().trim().toLowerCase();
        UserEntity targetUser = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        USER_NOT_FOUND,
                        "User not found with email: " + normalizedEmail
                ));

        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, targetUser.getId())) {
            throw new DuplicateResourceException(
                    MEMBER_ALREADY_EXISTS,
                    "User id=" + targetUser.getId() + " is already a member of workspace id=" + workspaceId
            );
        }

        WorkspaceMemberEntity newMembership = WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(targetUser)
                .role(request.role())
                .build();

        WorkspaceMemberEntity saved = workspaceMemberRepository.save(newMembership);
        return WorkspaceMemberResponse.fromEntity(saved);
    }

    /**
     * Получить список всех участников текущей организации
     */
    public List<WorkspaceMemberResponse> getWorkspaceMembers(Long currentUserId, Long workspaceId) {
        // Проверяем, что запрашивающий сам состоит в этом воркспейсе
        findMemberOrThrow(workspaceId, currentUserId);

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
        WorkspaceMemberEntity caller = findMemberOrThrow(workspaceId, currentUserId);
        validateCanManageMembers(caller.getRole());

        WorkspaceMemberEntity targetMember = findMemberOrThrow(workspaceId, targetUserId);

        // Владельца нельзя изменить через этот метод
        if (targetMember.getRole() == WorkspaceRole.OWNER || request.role() == WorkspaceRole.OWNER) {
            throw new BadRequestException(
                    ACCESS_DENIED,
                    "Cannot modify or assign OWNER role via role update. Use transfer ownership instead."
            );
        }

        // Обычный админ не может менять роль другого админа
        if (caller.getRole() == WorkspaceRole.ADMIN && targetMember.getRole() == WorkspaceRole.ADMIN) {
            throw new AccessDeniedException(ACCESS_DENIED, "Admin cannot modify role of another Admin");
        }

        targetMember.setRole(request.role());
        WorkspaceMemberEntity updated = workspaceMemberRepository.save(targetMember);
        return WorkspaceMemberResponse.fromEntity(updated);
    }

    /**
     * Передача прав владения организацией (Transfer Ownership)
     */
    @Transactional
    public WorkspaceMemberResponse transferOwnership(Long currentUserId, Long workspaceId, Long newOwnerUserId) {
        WorkspaceMemberEntity currentOwner = findMemberOrThrow(workspaceId, currentUserId);

        if (currentOwner.getRole() != WorkspaceRole.OWNER) {
            throw new AccessDeniedException(ACCESS_DENIED, "Only current OWNER can transfer workspace ownership");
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

        currentOwner.setRole(WorkspaceRole.ADMIN);
        newOwner.setRole(WorkspaceRole.OWNER);

        workspaceMemberRepository.save(currentOwner);
        WorkspaceMemberEntity updatedNewOwner = workspaceMemberRepository.save(newOwner);

        return WorkspaceMemberResponse.fromEntity(updatedNewOwner);
    }


    /**
     * Удалить участника или выйти из воркспейса
     */
    @Transactional
    public void removeMember(Long currentUserId, Long workspaceId, Long targetUserId) {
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
            validateCanManageMembers(caller.getRole());

            // Админ не может выгнать другого админа
            if (caller.getRole() == WorkspaceRole.ADMIN && targetMember.getRole() == WorkspaceRole.ADMIN) {
                throw new AccessDeniedException(ACCESS_DENIED, "Admin cannot remove another Admin");
            }
        }

        workspaceMemberRepository.delete(targetMember);
    }

    private WorkspaceMemberEntity findMemberOrThrow(Long workspaceId, Long userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        MEMBER_NOT_FOUND,
                        String.format("User id=%d is not a member of workspace id=%d", userId, workspaceId)
                ));
    }

    private void validateCanManageMembers(WorkspaceRole callerRole) {
        if (callerRole != WorkspaceRole.OWNER && callerRole != WorkspaceRole.ADMIN) {
            throw new AccessDeniedException(ACCESS_DENIED, "Only OWNER or ADMIN can manage workspace members");
        }
    }
}