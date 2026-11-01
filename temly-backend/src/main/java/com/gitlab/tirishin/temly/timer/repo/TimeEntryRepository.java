package com.gitlab.tirishin.temly.timer.repo;

import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TimeEntryRepository extends JpaRepository<@NonNull TimeEntryEntity,@NonNull Long> {

    /**
     * Получение активного таймера пользователя (если запущен).
     * EntityGraph позволяет избежать проблемы N+1, т.к. сразу подтягивает
     * проект через LEFT JOIN
     * */
    @EntityGraph(attributePaths = {"project"})
    Optional<TimeEntryEntity> findByUserIdAndEndTimeIsNull(Long userId);

    /**
     * Проверка запущенного таймера у пользователя
     * @return true если запущен
     * Позволяет быстро проверить данное условие, без подтягивания пользователя из БД.
    * */
    boolean existsByUserIdAndEndTimeIsNull(Long userId);

    /**
     * Поиск записи по её ID в пространстве
     * */
    @EntityGraph(attributePaths = {"project"})
    Optional<TimeEntryEntity> findByIdAndWorkspaceId(Long id, Long workspaceId);

    /**
     * История записей пользователя с пагинацией в пространстве
     * */
    @EntityGraph(attributePaths = {"project", "project.client", "user", "tags"})
    Page<@NonNull TimeEntryEntity> findAllByWorkspaceIdAndUserIdOrderByStartTimeDesc(
            Long workspaceId,
            Long userId,
            Pageable pageable
    );

    /**
     * Выборка всех записей по интервалу дат
     * */
    @Query("""
        SELECT t FROM TimeEntryEntity t
        LEFT JOIN FETCH t.project
        WHERE t.workspace.id = :workspaceId
          AND t.user.id = :userId
          AND t.startTime >= :from
          AND t.startTime < :to
        ORDER BY t.startTime DESC
    """)
    List<TimeEntryEntity> findAllByWorkspaceIdAndUserIdAndPeriodWithProject(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );

    /**
     * Выборка всех записей за сегодня (включая активные) с загрузкой проектов и пользователей
     * */
    @Query("""
        SELECT t FROM TimeEntryEntity t
        LEFT JOIN FETCH t.project
        JOIN FETCH t.user
        WHERE t.workspace.id = :workspaceId
          AND (t.startTime >= :startOfDay OR (t.endTime IS NULL AND t.startTime < :startOfDay))
        ORDER BY t.startTime ASC
    """)
    List<TimeEntryEntity> findAllTodayEntriesWithProjectAndUser(
            @Param("workspaceId") Long workspaceId,
            @Param("startOfDay") Instant startOfDay
    );

    /**
     * Последние завершенные записи для каждого пользователя пространства
     */
    @Query("""
        SELECT t FROM TimeEntryEntity t
        LEFT JOIN FETCH t.project
        JOIN FETCH t.user
        WHERE t.workspace.id = :workspaceId
          AND t.endTime = (
              SELECT MAX(t2.endTime)
              FROM TimeEntryEntity t2
              WHERE t2.workspace.id = :workspaceId
                AND t2.user.id = t.user.id
                AND t2.endTime IS NOT NULL
          )
    """)
    List<TimeEntryEntity> findLastCompletedEntriesPerUser(
            @Param("workspaceId") Long workspaceId
    );

    /**
     * Выборка всех завершенных записей пространства в интервале [from, to)
     * с поддержкой опциональных фильтров по пользователю и проекту.
     */
    @Query("""
        SELECT t FROM TimeEntryEntity t
        LEFT JOIN FETCH t.project p
        LEFT JOIN FETCH p.client c
        JOIN FETCH t.user
        WHERE t.workspace.id = :workspaceId
          AND t.endTime IS NOT NULL
          AND t.startTime >= :from
          AND t.startTime < :to
          AND t.user.id = :userId
        ORDER BY t.startTime ASC
    """)
    List<TimeEntryEntity> findAllCompletedInPeriodForDashboard(
            @Param("workspaceId") Long workspaceId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("userId") Long userId,
            Pageable pageable
    );

    /**
     * Гибкая выборка записей для модуля динамических отчетов.
     * Поддерживает множественные фильтры по пользователям, проектам, учет записей без проектов и поиск по описанию.
     */
    @Query("""
        SELECT t FROM TimeEntryEntity t
        LEFT JOIN FETCH t.project p
        LEFT JOIN FETCH p.client c
        JOIN FETCH t.user
        WHERE t.workspace.id = :workspaceId
          AND t.endTime IS NOT NULL
          AND t.startTime >= :from
          AND t.startTime < :to
          AND (:hasUserFilter = false OR t.user.id IN :userIds)
          AND (
              (:hasClientFilter = false AND (:includeWithoutProject = true OR t.project IS NOT NULL))
              OR (:hasClientFilter = true AND (
                  (t.project IS NOT NULL AND t.project.client.id IN :clientIds) 
                  OR (:includeWithoutProject = true AND t.project IS NULL)
              ))
          )
          AND (
              (:hasProjectFilter = false AND (:includeWithoutProject = true OR t.project IS NOT NULL))
              OR (:hasProjectFilter = true AND (
                  (t.project IS NOT NULL AND t.project.id IN :projectIds) 
                  OR (:includeWithoutProject = true AND t.project IS NULL)
              ))
          )
          AND (:hasTagFilter = false OR EXISTS (
              SELECT 1 FROM t.tags tg WHERE tg.id IN :tagIds
          ))
          AND (:hasSearchQuery = false OR LOWER(t.description) LIKE LOWER(CONCAT('%', :searchQuery, '%')))
        ORDER BY t.startTime ASC
    """)
    List<TimeEntryEntity> findAllForReport(
            @Param("workspaceId") Long workspaceId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("hasUserFilter") boolean hasUserFilter,
            @Param("userIds") Collection<Long> userIds,
            @Param("hasClientFilter") boolean hasClientFilter,
            @Param("clientIds") Collection<Long> clientIds,
            @Param("hasProjectFilter") boolean hasProjectFilter,
            @Param("projectIds") Collection<Long> projectIds,
            @Param("includeWithoutProject") boolean includeWithoutProject,
            @Param("hasTagFilter") boolean hasTagFilter,
            @Param("tagIds") Collection<Long> tagIds,
            @Param("hasSearchQuery") boolean hasSearchQuery,
            @Param("searchQuery") String searchQuery,
            Pageable pageable
    );

    /**
     * Выборка всех записей пользователя за неделю с жадной загрузкой проектов, клиентов и тегов.
     * DISTINCT защищает от декартова произведения при FETCH JOIN коллекции тегов.
     */
    @Query("""
        SELECT DISTINCT t FROM TimeEntryEntity t
        LEFT JOIN FETCH t.project p
        LEFT JOIN FETCH p.client c
        LEFT JOIN FETCH t.tags
        WHERE t.workspace.id = :workspaceId
          AND t.user.id = :userId
          AND t.startTime >= :from
          AND t.startTime < :to
        ORDER BY t.startTime DESC
    """)
    List<TimeEntryEntity> findAllForWeeklyTracker(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    /**
     * Безопасная выборка записей по списку ID для пакетных операций
     */
    @EntityGraph(attributePaths = {"tags", "project"})
    List<TimeEntryEntity> findAllByWorkspaceIdAndUserIdAndIdIn(
            Long workspaceId,
            Long userId,
            Collection<Long> ids
    );

    /**
     * Количество записей пользователя во всех пространствах с началом в интервале [from, to).
     */
    long countByUserIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(Long userId, Instant from, Instant to);

    /**
     * Удаляет пачку самых старых завершённых записей, начатых раньше границы. Запущенные таймеры не затрагиваются,
     * теги записей удаляет БД каскадно.
     *
     * @return число удалённых записей
     */
    @Modifying
    @Query(value = """
        DELETE FROM time_entries WHERE id IN (
            SELECT id FROM time_entries
            WHERE end_time IS NOT NULL AND start_time < :cutoff
            ORDER BY start_time
            LIMIT :batchSize
        )
    """, nativeQuery = true)
    int deleteOldestFinishedStartedBefore(@Param("cutoff") Instant cutoff, @Param("batchSize") int batchSize);

}
