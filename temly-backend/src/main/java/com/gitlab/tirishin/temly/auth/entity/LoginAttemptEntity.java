package com.gitlab.tirishin.temly.auth.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Table(name = "login_attempts")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginAttemptEntity {

    // Не связан с UserEntity, поскольку попытки входа учитываются и для незарегистрированных email.
    @Id
    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(name = "last_failed_at", nullable = false)
    private Instant lastFailedAt;

    @Column(name = "locked_until")
    private Instant lockedUntil;
}
