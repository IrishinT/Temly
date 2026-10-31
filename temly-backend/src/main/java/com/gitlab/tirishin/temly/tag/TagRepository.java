package com.gitlab.tirishin.temly.tag;

import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TagRepository extends JpaRepository<@NonNull TagEntity, @NonNull Long> {

    /**
     * Поиск тега по ID с проверкой принадлежности к воркспейсу
     */
    Optional<TagEntity> findByIdAndWorkspaceId(Long id, Long workspaceId);

    /**
     * Проверка существования тега с таким именем в воркспейсе (регистронезависимо)
     */
    boolean existsByWorkspaceIdAndNameIgnoreCase(Long workspaceId, String name);

    /**
     * Получение всех тегов воркспейса, отсортированных по имени
     */
    List<TagEntity> findAllByWorkspaceIdOrderByNameAsc(Long workspaceId);

    /**
     * Выборка тегов по списку ID с фильтрацией по воркспейсу (для валидации привязки к таймеру)
     */
    List<TagEntity> findAllByIdInAndWorkspaceId(Collection<Long> ids, Long workspaceId);


    /**
     * Получить количество тегов пространства.
     */
    long countByWorkspaceId(Long workspaceId);
}