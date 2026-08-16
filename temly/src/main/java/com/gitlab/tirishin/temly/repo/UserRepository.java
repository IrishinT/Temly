package com.gitlab.tirishin.temly.repo;

import com.gitlab.tirishin.temly.entities.UserEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<@NonNull UserEntity, @NonNull Long> {


    /**
    * Поиск пользователя по его email
    * */
    Optional<UserEntity> findByEmail(String email);

    /**
     * Проверка существования пользователя по email
     * */
    boolean existsByEmail(String email);

}
