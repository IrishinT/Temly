package com.gitlab.tirishin.temly.repo;

import com.gitlab.tirishin.temly.entities.ProjectEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<@NonNull ProjectEntity, @NonNull Long> {

    /**
     * Получить все проекты конкретного пользователя
     * */
    List<ProjectEntity> findAllByUserId(Long userId);


    /**
     * Безопасный поиск проекта по его идентификатору и идентификатору пользователя
     * Позволяет ограничить доступ к чужим проектам
     * */
    Optional<ProjectEntity> findByIdAndUserId(Long id, Long userId);

    /**
     * Проверяет существует ли проект у пользователя по названию проекта
     * */
    boolean existsByUserIdAndName(Long userId, String name);

    /**
     * Проверка принадлежности проекта пользователю.
     */
    boolean existsByIdAndUserId(Long id, Long userId);

}
