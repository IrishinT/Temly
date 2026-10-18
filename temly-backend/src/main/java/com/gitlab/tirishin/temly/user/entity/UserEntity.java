package com.gitlab.tirishin.temly.user.entity;

import jakarta.persistence.*;
import lombok.*;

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

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 100)
    @Builder.Default
    private String firstName = "";

    @Column(name = "last_name", nullable = false, length = 100)
    @Builder.Default
    private String lastName = "";

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private boolean isVerified = false;

    /**
     * Имя и фамилия для отображения в отчётах, дашборде и лайве
     */
    public String getFullName() {
        return (firstName + " " + lastName).trim();
    }
}
