package com.gitlab.tirishin.temly.repo;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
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
            @Param("to") Instant to
    );

}
