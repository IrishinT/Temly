package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;

@Repository
public interface WorkspaceRepository extends JpaRepository<@NonNull WorkspaceEntity, @NonNull Long> {

    /**
     * Количество рабочих пространств на сервере, кроме личных.
     */
    long countByIsPersonalFalse();

    /**
     * Удаляет личные пространства переданных пользователей.
     * Необходим для предотвращения появления осиротевших пространств при очистке пользователей.
     */
    @Modifying
    @Query(value = """
        DELETE FROM workspaces
        WHERE is_personal = true
          AND id IN (
              SELECT workspace_id FROM workspace_members
              WHERE user_id IN (:userIds)
          )
    """, nativeQuery = true)
    void deletePersonalWorkspacesByUserIds(@Param("userIds") Collection<Long> userIds);

}
