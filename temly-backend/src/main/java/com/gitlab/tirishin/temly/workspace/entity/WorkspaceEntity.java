package com.gitlab.tirishin.temly.workspace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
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

    @Column(name = "company_name", length = 255)
    private String companyName;

    @Column(name = "company_country", nullable = false, length = 2)
    @Builder.Default
    private String companyCountry = "RU";

    @Column(name = "company_tax_id", length = 32)
    private String companyTaxId;

    @Column(name = "company_address", length = 500)
    private String companyAddress;

    @Column(name = "currency_code", nullable = false, length = 3)
    @Builder.Default
    private String currencyCode = "RUB";

    @Column(name = "prevent_project_delete", nullable = false)
    @Builder.Default
    private boolean preventProjectDelete = false;

    @Column(name = "prevent_client_delete", nullable = false)
    @Builder.Default
    private boolean preventClientDelete = true;

    @Column(name = "edit_lock_days")
    private Integer editLockDays;

    @Column(name = "time_zone", length = 64)
    private String timeZone;

    @Column(name = "hourly_rate", precision = 12, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}