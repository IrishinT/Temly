package com.gitlab.tirishin.temly.projects.repo;

import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<@NonNull ClientEntity, @NonNull Long> {

    /**
     * Получить количество клиентов пространства.
     */
    long countByWorkspaceId(Long workspaceId);

    Optional<ClientEntity> findByIdAndWorkspaceId(Long id, Long workspaceId);

    List<ClientEntity> findAllByWorkspaceIdAndIdIn(Long workspaceId, List<Long> ids);

    boolean existsByWorkspaceIdAndName(Long workspaceId, String name);

    List<ClientEntity> findAllByWorkspaceIdOrderByNameAsc(Long workspaceId);

    @Query("""
        SELECT c FROM ClientEntity c
        WHERE c.workspace.id = :workspaceId
          AND (c.isArchived = false OR c.isArchived IS NULL)
        ORDER BY c.name ASC
    """)
    List<ClientEntity> findAllActiveByWorkspaceIdOrderByNameAsc(@Param("workspaceId") Long workspaceId);
}
