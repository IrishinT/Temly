package com.gitlab.tirishin.temly.user.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Table(name = "users")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", unique = true)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 100)
    @Builder.Default
    private String firstName = "";

    @Column(name = "last_name", nullable = false, length = 100)
    @Builder.Default
    private String lastName = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 20)
    @Builder.Default
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Column(name = "deletion_deadline")
    private Instant deletionDeadline;

    @Column(name = "cancellation_token_hash", unique = true, length = 64)
    private String cancellationTokenHash;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private boolean isVerified = false;

    /**
     * Версия токенов: растёт при смене и сбросе пароля, старые access-токены перестают приниматься
     */
    @Column(name = "token_version", nullable = false)
    @Builder.Default
    private long tokenVersion = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    /**
     * Имя и фамилия для отображения в отчётах, дашборде и лайве
     */
    public String getFullName() {
        return (firstName + " " + lastName).trim();
    }

    public boolean isActive() {
        return accountStatus == AccountStatus.ACTIVE;
    }

    /**
     * Отзывает все выданные access-токены, которые были получены до этого вызова
     */
    public void bumpTokenVersion() {
        tokenVersion++;
    }
}
