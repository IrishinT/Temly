package com.gitlab.tirishin.temly.auth.repo;

import com.gitlab.tirishin.temly.auth.entity.TokenType;
import com.gitlab.tirishin.temly.auth.entity.UserTokenEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface UserTokenRepository extends JpaRepository<@NonNull UserTokenEntity, @NonNull Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<UserTokenEntity> findByTokenHashAndType(String tokenHash, TokenType type);

    @Query("SELECT t.user.id FROM UserTokenEntity t WHERE t.tokenHash = :hash AND t.type = :type")
    Optional<Long> findOwnerId(@Param("hash") String hash, @Param("type") TokenType type);

    @Modifying
    @Query("DELETE FROM UserTokenEntity t WHERE t.user.id = :userId AND t.type = :type")
    void deleteAllByUserIdAndType(@Param("userId") Long userId, @Param("type") TokenType type);

    /**
     * Делает активные токены типа прежними: они перестают приниматься, но остаются для подсчета попыток.
     */
    @Modifying
    @Query("UPDATE UserTokenEntity t SET t.expiresAt = :now WHERE t.user.id = :userId AND t.type = :type AND t.expiresAt > :now")
    void expireAllByUserIdAndType(@Param("userId") Long userId, @Param("type") TokenType type, @Param("now") Instant now);

    // TODO: Учитывать окно расчёта cooldown при удалении просроченных токенов, чтобы не терять историю запросов.
    @Modifying
    @Query("DELETE FROM UserTokenEntity t WHERE t.expiresAt < :now")
    void deleteAllExpiredSince(@Param("now") Instant now);

    /**
     * Выборка даты создания последнего токена.
     */
    @Query("""
        SELECT t.createdAt
        FROM UserTokenEntity t
        WHERE t.user.id = :userId AND t.type = :type
        ORDER BY t.createdAt DESC
        LIMIT 1
    """)
    Optional<Instant> findLatestCreatedAtByUserIdAndType(
            @Param("userId") Long userId,
            @Param("type") TokenType type
    );

    /**
     * Подсчет количества токенов, созданных за указанный период (для вычисления прогрессии)
     */
    long countByUserIdAndTypeAndCreatedAtAfter(Long userId, TokenType type, Instant after);
}
