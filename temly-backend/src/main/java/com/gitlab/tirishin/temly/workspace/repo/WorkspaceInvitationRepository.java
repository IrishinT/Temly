package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.entity.InvitationStatus;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceInvitationEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkspaceInvitationRepository extends JpaRepository<@NonNull WorkspaceInvitationEntity, @NonNull Long> {

    /**
     * Поиск инвайта по хешу токена с подгрузкой воркспейса и пригласившего (для превью и принятия)
     */
    @EntityGraph(attributePaths = {"workspace", "invitedBy"})
    Optional<WorkspaceInvitationEntity> findByTokenHash(String tokenHash);

    /**
     * Поиск инвайта по ID и workspaceId (для отзыва или перевыпуска ссылки)
     */
    Optional<WorkspaceInvitationEntity> findByIdAndWorkspaceId(Long id, Long workspaceId);

    /**
     * Получить список всех инвайтов с указанным статусом (с подгрузкой того, кто пригласил)
     */
    @EntityGraph(attributePaths = {"invitedBy"})
    List<WorkspaceInvitationEntity> findAllByWorkspaceIdAndStatusOrderByCreatedAtDesc(Long workspaceId, InvitationStatus status);

    /**
     * Проверка: есть ли уже активный инвайт на этот email в данном воркспейсе
     */
    boolean existsByWorkspaceIdAndEmailIgnoreCaseAndStatus(Long workspaceId, String email, InvitationStatus status);

    /**
     * Количество активных (PENDING) приглашений в воркспейсе (для бронирования мест: active + pending)
     */
    long countByWorkspaceIdAndStatus(Long workspaceId, InvitationStatus status);

    /**
     * Количество созданных инвайтов за указанный период (для контроля суточного лимита)
     */
    long countByWorkspaceIdAndCreatedAtAfter(Long workspaceId, Instant after);

    /**
     * Удаление устаревших инвайтов:
     * 1) Завершённых (ACCEPTED, DECLINED, REVOKED), созданных ранее cutoff.
     * 2) Истёкших PENDING, срок действия которых закончился ранее cutoff.
     */
    @Modifying
    @Query("""
        DELETE FROM WorkspaceInvitationEntity i
        WHERE (i.status <> InvitationStatus.PENDING AND i.createdAt < :cutoff)
           OR (i.status = InvitationStatus.PENDING AND i.expiresAt < :cutoff)
    """)
    void deleteAllStaleBefore(@Param("cutoff") Instant cutoff);
}