package com.gitlab.tirishin.temly.repo;

import com.gitlab.tirishin.temly.entities.TokenType;
import com.gitlab.tirishin.temly.entities.UserTokenEntity;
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

    @Modifying
    @Query("DELETE FROM UserTokenEntity t WHERE t.user.id = :userId AND t.type = :type")
    void deleteAllByUserIdAndType(@Param("userId") Long userId, @Param("type") TokenType type);

    @Modifying
    @Query("DELETE FROM UserTokenEntity t WHERE t.expiresAt < :now")
    void deleteAllExpiredSince(@Param("now") Instant now);
}