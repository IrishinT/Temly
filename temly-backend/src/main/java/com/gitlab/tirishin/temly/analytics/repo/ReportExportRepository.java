package com.gitlab.tirishin.temly.analytics.repo;

import com.gitlab.tirishin.temly.analytics.entity.ReportExportEntity;
import lombok.NonNull;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReportExportRepository extends JpaRepository<@NonNull ReportExportEntity, @NonNull Long> {

    Optional<ReportExportEntity> findByIdAndWorkspace_Id(Long id, Long workspaceId);

    @EntityGraph(attributePaths = "createdBy")
    List<ReportExportEntity> findAllByWorkspace_IdAndExpiresAtAfterOrderByCreatedAtDescIdDesc(
            Long workspaceId,
            Instant now
    );

    @Query(value = """
            SELECT *
            FROM report_exports
            WHERE workspace_id = :workspaceId
            ORDER BY created_at DESC, id DESC
            OFFSET :maxExports
            """, nativeQuery = true)
    List<ReportExportEntity> findExcessExports(
            @Param("workspaceId") Long workspaceId,
            @Param("maxExports") int maxExports
    );

    List<ReportExportEntity> findAllByExpiresAtLessThanEqualOrWorkspaceIsNullOrderByExpiresAtAsc(
            Instant now,
            Pageable pageable
    );
}
