package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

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
}
