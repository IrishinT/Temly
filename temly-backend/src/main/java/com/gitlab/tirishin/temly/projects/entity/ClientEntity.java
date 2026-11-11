package com.gitlab.tirishin.temly.projects.entity;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Table(name = "clients")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClientEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private WorkspaceEntity workspace;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "color_id", nullable = false, length = 20)
    private PaletteColor color;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "hourly_rate", precision = 12, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "is_archived", nullable = false)
    @Builder.Default
    private boolean isArchived = false;
}