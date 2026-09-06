package com.gitlab.tirishin.temly.repo;

import com.gitlab.tirishin.temly.entities.ClientEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<@NonNull ClientEntity, @NonNull Long> {

    Optional<ClientEntity> findByIdAndWorkspaceId(Long id, Long workspaceId);

    boolean existsByWorkspaceIdAndName(Long workspaceId, String name);

    List<ClientEntity> findAllByWorkspaceIdOrderByNameAsc(Long workspaceId);

    List<ClientEntity> findAllByWorkspaceIdAndIsArchivedOrderByNameAsc(Long workspaceId, boolean isArchived);
}