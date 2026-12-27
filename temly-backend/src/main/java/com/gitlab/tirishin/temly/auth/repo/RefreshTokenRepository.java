package com.gitlab.tirishin.temly.auth.repo;

import com.gitlab.tirishin.temly.auth.entity.RefreshTokenEntity;
import jakarta.persistence.LockModeType;
import lombok.NonNull;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<@NonNull RefreshTokenEntity, @NonNull Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    @Query("SELECT r.user.id FROM RefreshTokenEntity r WHERE r.tokenHash = :hash")
    Optional<Long> findOwnerId(@Param("hash") String hash);

    /**
     * Сессия с блокировкой строки на время refresh.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RefreshTokenEntity r WHERE r.tokenHash = :tokenHash")
    Optional<RefreshTokenEntity> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    // TODO: Проверить необходимость исключения просроченных сессий при проверке лимита сессий пользователя.
    /**
     * Все сессии пользователя, от новых к старым (для лимита сессий)
     */
    List<RefreshTokenEntity> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity r WHERE r.tokenHash = :tokenHash")
    void deleteByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity r WHERE r.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity r WHERE r.expiresAt < :now")
    void deleteAllExpiredSince(@Param("now") Instant now);
}
