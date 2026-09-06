package com.gitlab.tirishin.temly.repo;

import com.gitlab.tirishin.temly.entities.ProjectEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<@NonNull ProjectEntity, @NonNull Long> {

    /**
     * Получить все проекты конкретного пространства
     * */
    @EntityGraph(attributePaths = {"client"})
    List<ProjectEntity> findAllByWorkspaceId(Long workspaceId);


    /**
     * Безопасный поиск проекта по его идентификатору и идентификатору проекта
     * Позволяет ограничить доступ к чужим проектам
     * */
    Optional<ProjectEntity> findByIdAndWorkspaceId(Long id, Long workspaceId);

    /**
     * Проверяет существует ли проект в пространстве по названию проекта
     * */
    boolean existsByWorkspaceIdAndName(Long workspaceId, String name);

    /**
     * Проверка принадлежности проекта пространству.
     */
    boolean existsByIdAndWorkspaceId(Long id, Long workspaceId);

    /**
     * Получить только активные проекты для селектора Timer Bar.
     * Проект считается активным, если он сам не в архиве И (у него нет клиента ИЛИ его клиент не в архиве).
     */
    @Query("""
        SELECT p FROM ProjectEntity p
        LEFT JOIN FETCH p.client c
        WHERE p.workspace.id = :workspaceId
          AND p.isArchived = false
          AND (c IS NULL OR c.isArchived = false)
        ORDER BY c.name ASC, p.name ASC
    """)
    List<ProjectEntity> findAllActiveForSelector(@Param("workspaceId") Long workspaceId);

}
