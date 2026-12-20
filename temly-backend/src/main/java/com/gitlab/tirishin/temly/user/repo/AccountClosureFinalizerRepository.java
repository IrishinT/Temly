package com.gitlab.tirishin.temly.user.repo;

import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest.Action;
import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest.WorkspaceDecision;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class AccountClosureFinalizerRepository {

    private final JdbcTemplate jdbc;

    public List<Long> lockUserRows(long userId) {
        return jdbc.queryForList("""
                SELECT id FROM users WHERE id = ? OR id IN (
                    SELECT successor_user_id FROM account_closure_workspace_actions WHERE user_id = ?
                ) ORDER BY id FOR UPDATE
                """, Long.class, userId, userId);
    }

    public List<WorkspaceDecision> findWorkspaceDecisions(long userId) {
        return jdbc.query("""
                SELECT workspace_id, action, successor_user_id FROM account_closure_workspace_actions
                WHERE user_id = ? ORDER BY workspace_id
                """, (rs, row) -> new WorkspaceDecision(rs.getLong(1), Action.valueOf(rs.getString(2)),
                rs.getObject(3, Long.class)), userId);
    }

    public List<Long> lockOwnedWorkspaceIds(long userId) {
        return jdbc.queryForList("""
                SELECT w.id FROM workspaces w JOIN workspace_members m ON m.workspace_id = w.id
                WHERE m.user_id = ? AND m.role = 'OWNER' AND NOT w.is_personal
                ORDER BY w.id FOR UPDATE OF w, m
                """, Long.class, userId);
    }

    public boolean lockActiveWorkspaceMember(long workspaceId, long userId) {
        return !jdbc.queryForList("""
                SELECT m.id FROM workspace_members m JOIN users u ON u.id = m.user_id
                WHERE m.workspace_id = ? AND m.user_id = ? AND u.account_status = 'ACTIVE'
                FOR UPDATE OF m
                """, Long.class, workspaceId, userId).isEmpty();
    }

    public void deleteWorkspace(long workspaceId) {
        jdbc.update("DELETE FROM workspaces WHERE id = ?", workspaceId);
    }

    public void transferWorkspaceOwnership(long workspaceId, long formerOwnerId, long successorUserId) {
        jdbc.update("""
                INSERT INTO workspace_activity_log
                    (workspace_id, actor_user_id, event_type, subject_type, subject_id, details)
                SELECT m.workspace_id, ?, 'MEMBER_REMOVED', 'MEMBER', m.user_id,
                       jsonb_build_object('name', concat_ws(' ', u.first_name, u.last_name))
                FROM workspace_members m
                JOIN users u ON u.id = m.user_id
                WHERE m.workspace_id = ? AND m.user_id = ?
                """, formerOwnerId, workspaceId, formerOwnerId);
        jdbc.update("""
                INSERT INTO workspace_activity_log
                    (workspace_id, actor_user_id, event_type, subject_type, subject_id, details)
                SELECT m.workspace_id, ?, 'MEMBER_ROLE_CHANGED', 'MEMBER', m.user_id,
                       jsonb_build_object(
                           'name', concat_ws(' ', u.first_name, u.last_name),
                           'fromRole', m.role, 'toRole', 'OWNER'
                       )
                FROM workspace_members m
                JOIN users u ON u.id = m.user_id
                WHERE m.workspace_id = ? AND m.user_id = ?
                """, formerOwnerId, workspaceId, successorUserId);
        jdbc.update("DELETE FROM workspace_members WHERE workspace_id = ? AND user_id = ?",
                workspaceId, formerOwnerId);
        jdbc.update("UPDATE workspace_members SET role = 'OWNER' WHERE workspace_id = ? AND user_id = ?",
                workspaceId, successorUserId);
    }

    public void deletePersonalWorkspace(long userId) {
        jdbc.update("""
                DELETE FROM workspaces w USING workspace_members m WHERE w.id = m.workspace_id
                AND w.is_personal AND m.role = 'OWNER' AND m.user_id = ?
                """, userId);
    }

    public void deleteMemberships(long userId) {
        jdbc.update("""
                INSERT INTO workspace_activity_log
                    (workspace_id, actor_user_id, event_type, subject_type, subject_id, details)
                SELECT m.workspace_id, ?, 'MEMBER_REMOVED', 'MEMBER', m.user_id,
                       jsonb_build_object('name', concat_ws(' ', u.first_name, u.last_name))
                FROM workspace_members m
                JOIN users u ON u.id = m.user_id
                WHERE m.user_id = ?
                """, userId, userId);
        jdbc.update("DELETE FROM workspace_members WHERE user_id = ?", userId);
    }

    public void deleteLoginAttempts(String email) {
        jdbc.update("DELETE FROM login_attempts WHERE email = ?", email);
    }

    public void deleteInvitationsForEmail(String email) {
        jdbc.update("DELETE FROM workspace_invitations WHERE lower(email) = lower(?)", email);
    }

    public void revokeInvitationsCreatedBy(long userId) {
        jdbc.update("""
                UPDATE workspace_invitations SET status = 'REVOKED'
                WHERE invited_by_user_id = ? AND status = 'PENDING' AND expires_at > CURRENT_TIMESTAMP
                """, userId);
    }

    public void deleteRefreshTokens(long userId) {
        jdbc.update("DELETE FROM refresh_tokens WHERE user_id = ?", userId);
    }

    public void deleteUserTokens(long userId) {
        jdbc.update("DELETE FROM user_tokens WHERE user_id = ?", userId);
    }

    public void clearRequestData(long userId) {
        jdbc.update("DELETE FROM account_closure_workspace_actions WHERE user_id = ?", userId);
        jdbc.update("DELETE FROM account_closure_mail_requests WHERE user_id = ?", userId);
    }
}
