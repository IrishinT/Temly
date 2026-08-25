package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.UserEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.exceptions.AccessDeniedException;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.dto.workspace.CreateWorkspaceRequest;
import com.gitlab.tirishin.temly.models.dto.workspace.UpdateWorkspaceRequest;
import com.gitlab.tirishin.temly.models.dto.workspace.UserWorkspaceResponse;
import com.gitlab.tirishin.temly.models.dto.workspace.WorkspaceResponse;
import com.gitlab.tirishin.temly.repo.UserRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    /**
     * Создать новое пространство
     */
    @Transactional
    public WorkspaceResponse createWorkspace(Long userId, CreateWorkspaceRequest request) {
        UserEntity userProxy = userRepository.getReferenceById(userId);

        WorkspaceEntity workspace = WorkspaceEntity.builder()
                .name(request.name().trim())
                .isPersonal(false)
                .build();
        WorkspaceEntity savedWorkspace = workspaceRepository.save(workspace);

        WorkspaceMemberEntity membership = WorkspaceMemberEntity.builder()
                .workspace(savedWorkspace)
                .user(userProxy)
                .role(WorkspaceRole.OWNER)
                .build();
        workspaceMemberRepository.save(membership);

        return WorkspaceResponse.fromEntity(savedWorkspace);
    }

    /**
     * Получить список всех пространств текущего пользователя с его ролями в них
     */
    public List<UserWorkspaceResponse> getMyWorkspaces(Long userId) {
        return workspaceMemberRepository.findAllByUserId(userId)
                .stream()
                .map(UserWorkspaceResponse::fromMemberEntity)
                .toList();
    }

    /**
     * Получить информацию о конкретном пространстве
     */
    public WorkspaceResponse getWorkspaceById(Long userId, Long workspaceId) {
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);
        return WorkspaceResponse.fromEntity(member.getWorkspace());
    }

    /**
     * Переименовать пространство
     */
    @Transactional
    public WorkspaceResponse updateWorkspace(Long userId, Long workspaceId, UpdateWorkspaceRequest request) {
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);

        if (member.getRole() == WorkspaceRole.MEMBER) {
            throw new AccessDeniedException(ACCESS_DENIED, "Only OWNER or ADMIN can rename workspace");
        }

        WorkspaceEntity workspace = member.getWorkspace();

        if (workspace.isPersonal()) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_EDIT_FORBIDDEN,
                    "Cannot rename personal workspace id=" + workspaceId
            );
        }

        workspace.setName(request.name().trim());
        WorkspaceEntity updated = workspaceRepository.save(workspace);

        return WorkspaceResponse.fromEntity(updated);
    }

    /**
     * Удалить пространство
     */
    @Transactional
    public void deleteWorkspace(Long userId, Long workspaceId) {
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);

        if (member.getRole() != WorkspaceRole.OWNER) {
            throw new AccessDeniedException(ACCESS_DENIED, "Only OWNER can delete workspace");
        }

        WorkspaceEntity workspace = member.getWorkspace();

        if (workspace.isPersonal()) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_DELETE_FORBIDDEN,
                    "Cannot delete personal workspace id=" + workspaceId
            );
        }

        workspaceRepository.delete(workspace);
    }

    private WorkspaceMemberEntity findMemberOrThrow(Long workspaceId, Long userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        WORKSPACE_NOT_FOUND,
                        String.format("Workspace id=%d not found or user id=%d is not a member", workspaceId, userId)
                ));
    }
}