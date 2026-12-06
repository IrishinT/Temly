package com.gitlab.tirishin.temly.user.repo;

import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ACCESS_DENIED;
import jakarta.persistence.LockModeType;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<@NonNull UserEntity, @NonNull Long> {

    /**
    * Поиск пользователя по его email
    * */
    Optional<UserEntity> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserEntity u WHERE u.id = :id")
    Optional<UserEntity> findByIdForUpdate(@Param("id") Long id);

    default UserEntity lockActiveUser(Long id) {
        return findByIdForUpdate(id).filter(UserEntity::isActive).orElseThrow(() ->
                new AccessDeniedException(ACCESS_DENIED, "Account is unavailable"));
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findByCancellationTokenHash(String hash);

    /**
     * Поиск пользователя по email с блокировкой строки до конца транзакции.
     * Нужен, чтобы параллельные запросы повторной отправки письма выполнялись по очереди.
     * */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserEntity u WHERE u.email = :email")
    Optional<UserEntity> findByEmailForUpdate(@Param("email") String email);

    /**
     * Проверка существования пользователя по email
     * */
    boolean existsByEmail(String email);

    @Query("SELECT count(u) FROM UserEntity u WHERE u.accountStatus <> CLOSED")
    long countOpenAccounts();

    @Query(value = """
            SELECT id FROM users WHERE account_status = 'DELETION_PENDING'
            AND deletion_deadline <= CURRENT_TIMESTAMP AND id > :afterId ORDER BY id LIMIT 100
            """, nativeQuery = true)
    List<Long> findNextExpiredAccountClosureIds(@Param("afterId") long afterId);

    /**
     * Поиск идентификаторов неподтверждённых пользователей, созданных ранее указанной даты.
     */
    @Query("SELECT u.id FROM UserEntity u WHERE u.isVerified = false AND u.accountStatus = ACTIVE AND u.createdAt < :cutoff")
    List<Long> findUnverifiedUserIdsCreatedBefore(@Param("cutoff") Instant cutoff);

    /**
     * Пакетное удаление пользователей по списку ID.
     */
    @Modifying
    @Query("DELETE FROM UserEntity u WHERE u.id IN :ids")
    void deleteAllByIdIn(@Param("ids") Collection<Long> ids);

}
