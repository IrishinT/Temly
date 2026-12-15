package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkspaceActivityLogRepository extends JpaRepository<@NonNull WorkspaceActivityLogEntity, @NonNull Long> {

    @EntityGraph(attributePaths = "actor")
    Page<@NonNull WorkspaceActivityLogEntity> findAllByWorkspaceIdOrderByOccurredAtDescIdDesc(
            Long workspaceId,
            Pageable pageable
    );
}
