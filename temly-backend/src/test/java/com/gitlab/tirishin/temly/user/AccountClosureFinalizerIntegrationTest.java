package com.gitlab.tirishin.temly.user;

import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.user.entity.AccountStatus;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.user.service.AccountClosureFinalizer;
import com.gitlab.tirishin.temly.user.service.AccountClosureScheduler;
import com.gitlab.tirishin.temly.mail.SMTPService;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestPropertySource;

import java.util.Optional;
import java.time.Instant;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@IntegrationTest
@TestPropertySource(properties = "application.account-closure.check-interval=1d")
class AccountClosureFinalizerIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired AccountClosureFinalizer finalizer;
    @Autowired AccountClosureScheduler scheduler;
    @MockitoBean SMTPService mail;
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    private long owner, successor, personal, transfer, remove;

    @BeforeEach
    void setup() {
        TestDatabase.truncateAll(jdbc);
        owner = user("owner@example.com");
        successor = user("next@example.com");
        personal = workspace(true);
        remove = workspace(false);
        transfer = workspace(false);
        jdbc.update("INSERT INTO workspace_members(workspace_id,user_id,role) VALUES (?,?,'MEMBER')", transfer, successor);
        jdbc.update("INSERT INTO account_closure_workspace_actions VALUES (?,?,'DELETE',NULL),(?,?,'TRANSFER',?)",
                owner, remove, owner, transfer, successor);
        jdbc.update("""
                UPDATE users SET account_status='DELETION_PENDING', deletion_deadline=now()-interval '1 minute',
                cancellation_token_hash='hash' WHERE id=?
                """, owner);
    }

    @Test
    void closesOnceAndPreservesTeamHistory() throws Exception {
        jdbc.update("""
                INSERT INTO time_entries(workspace_id,user_id,start_time,original_start_time,end_time,duration,updated_by)
                VALUES (?,?,now()-interval '1 hour',now()-interval '1 hour',now(),3600,?)
                """, transfer, owner, owner);
        assertTrue(finalizer.finish(owner).isEmpty());
        assertTrue(finalizer.finish(owner).isEmpty());
        var closed = users.findById(owner).orElseThrow();
        assertEquals(AccountStatus.CLOSED, closed.getAccountStatus());
        assertNull(closed.getEmail());
        assertNull(closed.getPasswordHash());
        assertEquals("Иван Петров", closed.getFullName());
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM workspaces WHERE id IN (?,?)", Long.class, personal, remove));
        assertEquals(successor, jdbc.queryForObject("SELECT user_id FROM workspace_members WHERE workspace_id=? AND role='OWNER'", Long.class, transfer));
        assertEquals(3600L, jdbc.queryForObject("SELECT duration FROM time_entries WHERE workspace_id=? AND user_id=? AND updated_by=?", Long.class, transfer, owner, owner));
        assertNotEquals(owner, user("owner@example.com"));
        mvc.perform(post("/api/v1/reports/entries")
                        .header("Authorization", "Bearer " + jwt.generateToken(successor, "next@example.com", 0))
                        .header("X-Workspace-Id", transfer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"from":"%s","to":"%s","userIds":[%d],"page":0,"size":10}
                                """.formatted(Instant.now().minusSeconds(7200), Instant.now(), owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].userName").value("Иван Петров"))
                .andExpect(jsonPath("$.content[0].userEmail").doesNotExist())
                .andExpect(jsonPath("$.content[0].updatedByName").value("Иван Петров"));
    }

    @Test
    void missingSuccessorCancelsEvenAnExplicitDeletion() {
        jdbc.update("DELETE FROM workspace_members WHERE workspace_id=? AND user_id=?", transfer, successor);
        assertEquals(Optional.of("owner@example.com"), finalizer.finish(owner));
        assertEquals(AccountStatus.ACTIVE, users.findById(owner).orElseThrow().getAccountStatus());
        assertEquals(3L, jdbc.queryForObject("SELECT count(*) FROM workspace_members WHERE user_id=? AND role='OWNER'", Long.class, owner));
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM account_closure_workspace_actions WHERE user_id=?", Long.class, owner));
    }

    private long user(String email) {
        return jdbc.queryForObject("""
                INSERT INTO users(email,password_hash,first_name,last_name,is_verified)
                VALUES (?,'hash','Иван','Петров',true) RETURNING id
                """, Long.class, email);
    }

    @Test
    void requestBlocksAccessUntilSingleUseCancellation() throws Exception {
        String email = "personal@example.com";
        long id = user(email);
        String bearer = "Bearer " + jwt.generateToken(id, email, 0);
        mvc.perform(post("/api/v1/users/me/closure").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"workspaces\":[]}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.deletionDeadline").isString());
        var token = ArgumentCaptor.forClass(String.class);
        verify(mail).sendClosureCancellation(any(), token.capture(), any(), any(), any());
        scheduler.processExpired();
        assertEquals(AccountStatus.DELETION_PENDING, users.findById(id).orElseThrow().getAccountStatus());
        mvc.perform(get("/api/v1/users/me").header("Authorization", bearer))
                .andExpect(status().isUnauthorized());
        String body = "{\"token\":\"" + token.getValue() + "\"}";
        mvc.perform(post("/api/v1/auth/closure/cancel").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNoContent());
        assertEquals(AccountStatus.ACTIVE, users.findById(id).orElseThrow().getAccountStatus());
        mvc.perform(post("/api/v1/auth/closure/cancel").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/users/me").header("Authorization", bearer))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void closureRequestRequiresDecisionsForOwnedTeamWorkspacesAndTransfersOwnershipOnFinalization() throws Exception {
        long userId = user("request-owner@example.com");
        long personalId = workspaceFor(userId, true);
        long teamId = workspaceFor(userId, false);
        long nextUserId = user("request-next@example.com");
        jdbc.update("INSERT INTO workspace_members(workspace_id,user_id,role) VALUES (?,?,'MEMBER')", teamId, nextUserId);
        String bearer = "Bearer " + jwt.generateToken(userId, "request-owner@example.com", 0);

        mvc.perform(post("/api/v1/users/me/closure").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"workspaces\":[]}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/users/me/closure").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaces\":[{\"workspaceId\":" + teamId +
                                ",\"action\":\"TRANSFER\",\"successorUserId\":" + nextUserId + "}]}"))
                .andExpect(status().isAccepted());
        assertEquals(1L, jdbc.queryForObject("SELECT count(*) FROM account_closure_workspace_actions WHERE user_id=? AND workspace_id=?", Long.class, userId, teamId));
        assertEquals(AccountStatus.DELETION_PENDING, users.findById(userId).orElseThrow().getAccountStatus());

        jdbc.update("UPDATE users SET deletion_deadline=now()-interval '1 minute' WHERE id=?", userId);
        assertTrue(finalizer.finish(userId).isEmpty());
        assertEquals(nextUserId, jdbc.queryForObject("SELECT user_id FROM workspace_members WHERE workspace_id=? AND role='OWNER'", Long.class, teamId));
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM workspaces WHERE id=?", Long.class, personalId));
    }

    @Test
    void expiredCancellationTokenCannotRestoreAccountOrDeleteWorkspaceDecisions() throws Exception {
        String email = "expired@example.com";
        long id = user(email);
        long team = workspaceFor(id, false);
        jdbc.update("INSERT INTO account_closure_workspace_actions VALUES (?,?,'DELETE',NULL)", id, team);
        String rawToken = "expired-cancellation-token";
        jdbc.update("UPDATE users SET account_status='DELETION_PENDING', deletion_deadline=now()-interval '1 second', cancellation_token_hash=? WHERE id=?",
                org.apache.commons.codec.digest.DigestUtils.sha256Hex(rawToken), id);

        mvc.perform(post("/api/v1/auth/closure/cancel").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken + "\"}"))
                .andExpect(status().isBadRequest());
        assertEquals(AccountStatus.DELETION_PENDING, users.findById(id).orElseThrow().getAccountStatus());
        assertEquals(1L, jdbc.queryForObject("SELECT count(*) FROM account_closure_workspace_actions WHERE user_id=?", Long.class, id));
    }

    @Test
    void schedulerCleansInvitationsAndAttemptsByEmailAndUserId() {
        jdbc.update("INSERT INTO login_attempts VALUES ('owner@example.com',1,now(),NULL)");
        jdbc.update("""
                INSERT INTO workspace_invitations(workspace_id,email,invited_by_user_id,token_hash,expires_at)
                VALUES (?,'owner@example.com',?,'incoming',now()+interval '1 day'),
                       (?,'other@example.com',?,'outgoing',now()+interval '1 day')
                """, transfer, successor, transfer, owner);
        scheduler.processExpired();
        assertEquals(AccountStatus.CLOSED, users.findById(owner).orElseThrow().getAccountStatus());
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM login_attempts WHERE email='owner@example.com'", Long.class));
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM workspace_invitations WHERE token_hash='incoming'", Long.class));
        assertEquals("REVOKED", jdbc.queryForObject("SELECT status FROM workspace_invitations WHERE token_hash='outgoing'", String.class));
    }

    private long workspace(boolean isPersonal) {
        long id = jdbc.queryForObject("INSERT INTO workspaces(name,is_personal) VALUES ('Пространство',?) RETURNING id",
                Long.class, isPersonal);
        jdbc.update("INSERT INTO workspace_members(workspace_id,user_id,role) VALUES (?,?,'OWNER')", id, owner);
        return id;
    }

    private long workspaceFor(long userId, boolean isPersonal) {
        long id = jdbc.queryForObject("INSERT INTO workspaces(name,is_personal) VALUES ('Workspace',?) RETURNING id", Long.class, isPersonal);
        jdbc.update("INSERT INTO workspace_members(workspace_id,user_id,role) VALUES (?,?,'OWNER')", id, userId);
        return id;
    }
}
