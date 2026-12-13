package com.gitlab.tirishin.temly.projects.repo;

import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<@NonNull ProjectEntity, @NonNull Long> {

    /**
     * Получить количество проектов пространства.
     */
    long countByWorkspaceId(Long workspaceId);

    /**
     * Получить все проекты конкретного пространства
     *
     */
    @EntityGraph(attributePaths = {"client"})
    List<ProjectEntity> findAllByWorkspaceId(Long workspaceId);

    @EntityGraph(attributePaths = {"client"})
    List<ProjectEntity> findAllByWorkspaceIdAndIsArchived(Long workspaceId, boolean isArchived);

    @EntityGraph(attributePaths = {"client"})
    List<ProjectEntity> findAllByWorkspaceIdOrderByNameAsc(Long workspaceId);

    /**
     * Выборка ТОЛЬКО активных проектов для Timer Bar:
     * Сам проект активен И его клиент активен
     */
    @Query("""
        SELECT p FROM ProjectEntity p
        JOIN FETCH p.client c
        WHERE p.workspace.id = :workspaceId
          AND p.isArchived = false
          AND c.isArchived = false
        ORDER BY c.name ASC, p.name ASC
    """)
    List<ProjectEntity> findAllActiveByWorkspaceId(@Param("workspaceId") Long workspaceId);

    /**
     * Безопасный поиск проекта по его идентификатору и идентификатору проекта
     * Позволяет ограничить доступ к чужим проектам
     *
     */
    @EntityGraph(attributePaths = {"client"})
    Optional<ProjectEntity> findByIdAndWorkspaceId(Long id, Long workspaceId);

    List<ProjectEntity> findAllByWorkspaceIdAndIdIn(Long workspaceId, List<Long> ids);

    /**
     * Проверяет существует ли проект в пространстве по названию проекта
     *
     */
    boolean existsByWorkspaceIdAndName(Long workspaceId, String name);

    /**
     * Проверка принадлежности проекта пространству.
     */
    boolean existsByIdAndWorkspaceId(Long id, Long workspaceId);

    /**
     * Поиск всех проектов с преданным client_Id
     */
    List<ProjectEntity> findAllByClient_Id(Long clientId);

    /**
     * Проверка наличия проектов у клиента с преданным client_Id
     */
    boolean existsByClient_Id(Long clientId);
}
