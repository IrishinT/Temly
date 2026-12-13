package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import lombok.NonNull;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkspaceMemberRepository extends JpaRepository<@NonNull WorkspaceMemberEntity, @NonNull Long> {

    /**
     * Получить все пространства пользователя вместе с его ролями в них.
     */
    @EntityGraph(attributePaths = {"workspace"})
    List<WorkspaceMemberEntity> findAllByUserId(Long userId);

    /**
     * Поиск конкретной записи об участии (пространство подгружается сразу: нужен признак personal)
     */
    @EntityGraph(attributePaths = {"workspace"})
    Optional<WorkspaceMemberEntity> findByWorkspaceIdAndUserId(Long workspaceId, Long userId);

    /**
     * Проверка - есть пользователь в воркспейсе?
     */
    boolean existsByWorkspaceIdAndUserId(Long workspaceId, Long userId);

    /**
     * Получить список всех участников конкретного пространства.
     */
    @EntityGraph(attributePaths = {"user"})
    List<WorkspaceMemberEntity> findAllByWorkspaceId(Long workspaceId);

    @EntityGraph(attributePaths = "user")
    List<WorkspaceMemberEntity> findAllByWorkspaceIdAndUserIdIn(Long workspaceId, List<Long> userIds);

    /**
     * Получить общее количество участников пространства.
     */
    long countByWorkspaceId(Long workspaceId);

    /**
     * Количество командных (не личных) пространств, в которых пользователь имеет указанную роль.
     */
    long countByUserIdAndRoleAndWorkspaceIsPersonalFalse(Long userId, WorkspaceRole role);

}
