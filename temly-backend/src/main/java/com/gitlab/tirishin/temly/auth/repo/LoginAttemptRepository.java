package com.gitlab.tirishin.temly.auth.repo;

import com.gitlab.tirishin.temly.auth.entity.LoginAttemptEntity;
import jakarta.persistence.LockModeType;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface LoginAttemptRepository extends JpaRepository<@NonNull LoginAttemptEntity, @NonNull String> {

    /**
     * Создает строку счетчика, если ее еще нет. Нужна, чтобы параллельные запросы
     * для нового email не упали на вставке и затем выстроились в очередь на блокировке строки.
     */
    @Modifying
    @Query(value = """
        INSERT INTO login_attempts (email, failed_count, last_failed_at)
        VALUES (:email, 0, :now)
        ON CONFLICT (email) DO NOTHING
    """, nativeQuery = true)
    void insertIfAbsent(@Param("email") String email, @Param("now") Instant now);

    /**
     * Выборка строки счетчика с блокировкой на запись.
     * Параллельные неудачные входы для одного email учитываются по очереди.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM LoginAttemptEntity a WHERE a.email = :email")
    Optional<LoginAttemptEntity> findByEmailForUpdate(@Param("email") String email);

    @Modifying
    @Query("DELETE FROM LoginAttemptEntity a WHERE a.email = :email")
    void deleteByEmail(@Param("email") String email);

    /**
     * Удаление устаревших строк: нет активной блокировки и давно не было неудач.
     */
    @Modifying
    @Query("""
        DELETE FROM LoginAttemptEntity a
        WHERE a.lastFailedAt < :threshold
          AND (a.lockedUntil IS NULL OR a.lockedUntil < :now)
    """)
    void deleteAllStale(@Param("threshold") Instant threshold, @Param("now") Instant now);
}
