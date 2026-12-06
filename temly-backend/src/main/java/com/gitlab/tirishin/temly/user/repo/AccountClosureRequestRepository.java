package com.gitlab.tirishin.temly.user.repo;

import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest.WorkspaceDecision;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AccountClosureRequestRepository {

    private final JdbcTemplate jdbc;

    public boolean reserveMailDelivery(long userId, String tokenHash) {
        return jdbc.update("""
                INSERT INTO account_closure_mail_requests (user_id, token_hash) VALUES (?, ?)
                ON CONFLICT (user_id) DO UPDATE SET token_hash = EXCLUDED.token_hash, started_at = CURRENT_TIMESTAMP
                WHERE account_closure_mail_requests.started_at < CURRENT_TIMESTAMP - INTERVAL '5 minutes'
                """, userId, tokenHash) > 0;
    }

    public int releaseMailDelivery(long userId, String tokenHash) {
        return jdbc.update("DELETE FROM account_closure_mail_requests WHERE user_id = ? AND token_hash = ?",
                userId, tokenHash);
    }

    public void saveWorkspaceDecision(long userId, WorkspaceDecision decision) {
        jdbc.update("""
                INSERT INTO account_closure_workspace_actions (user_id, workspace_id, action, successor_user_id)
                VALUES (?, ?, ?, ?)
                """, userId, decision.workspaceId(), decision.action().name(), decision.successorUserId());
    }

    public void deleteWorkspaceDecisions(long userId) {
        jdbc.update("DELETE FROM account_closure_workspace_actions WHERE user_id = ?", userId);
    }
}
