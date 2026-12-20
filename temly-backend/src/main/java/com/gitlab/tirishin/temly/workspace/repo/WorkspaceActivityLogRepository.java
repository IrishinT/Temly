package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface WorkspaceActivityLogRepository extends
        JpaRepository<@NonNull WorkspaceActivityLogEntity, @NonNull Long>,
        JpaSpecificationExecutor<@NonNull WorkspaceActivityLogEntity> {

    @Override
    @EntityGraph(attributePaths = "actor")
    Page<@NonNull WorkspaceActivityLogEntity> findAll(
            Specification<WorkspaceActivityLogEntity> specification,
            Pageable pageable
    );

    @Modifying
    @Query(value = """
            DELETE FROM workspace_activity_log WHERE id IN (
                SELECT id FROM workspace_activity_log
                WHERE occurred_at < :cutoff
                ORDER BY occurred_at, id
                LIMIT :batchSize
            )
            """, nativeQuery = true)
    int deleteOldestOccurredBefore(@Param("cutoff") Instant cutoff, @Param("batchSize") int batchSize);
}
