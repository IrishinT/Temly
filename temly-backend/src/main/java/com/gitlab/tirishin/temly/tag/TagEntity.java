package com.gitlab.tirishin.temly.tag;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Table(name = "tags")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TagEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private WorkspaceEntity workspace;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "color_id", nullable = false, length = 20)
    private PaletteColor color;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}