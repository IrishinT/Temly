package com.gitlab.tirishin.temly.workspace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Table(name = "workspaces")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkspaceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "is_personal", nullable = false)
    @Builder.Default
    private boolean isPersonal = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}