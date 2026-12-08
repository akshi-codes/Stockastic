package com.stockastic.identity.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Map;
import java.time.Instant;

import com.stockastic.identity.audit.AuditEventCommand;
import com.stockastic.identity.audit.AuditEventService;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("database")
public class WalletProvisioningStore {
    private final JdbcTemplate jdbc;
    private final AuditEventService audit;

    public WalletProvisioningStore(JdbcTemplate jdbc, AuditEventService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(UUID userId, UUID correlationId) {
        jdbc.update("""
                INSERT INTO identity.wallet_provisioning (user_id, idempotency_key, correlation_id)
                VALUES (?, ?, ?)
                """, userId, userId, correlationId);
        record(new Intent(userId, userId, correlationId), "PENDING", "REGISTRATION_COMMITTED");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<Intent> claim(UUID userId) {
        var claimed = jdbc.query("""
                UPDATE identity.wallet_provisioning
                SET state = 'IN_FLIGHT', reason = 'DISPATCH_STARTED', updated_at = CURRENT_TIMESTAMP
                WHERE user_id = ? AND state = 'PENDING'
                RETURNING user_id, idempotency_key, correlation_id
                """, (rs, index) -> new Intent(rs.getObject("user_id", UUID.class),
                rs.getObject("idempotency_key", UUID.class), rs.getObject("correlation_id", UUID.class)), userId)
                .stream().findFirst();
        claimed.ifPresent(intent -> record(intent, "IN_FLIGHT", "DISPATCH_STARTED"));
        return claimed;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finish(UUID userId, boolean succeeded, String reason) {
        String state = succeeded ? "SUCCEEDED" : "RECONCILIATION_REQUIRED";
        jdbc.query("""
                UPDATE identity.wallet_provisioning SET state = ?, reason = ?, updated_at = CURRENT_TIMESTAMP
                WHERE user_id = ? AND state = 'IN_FLIGHT'
                RETURNING user_id, idempotency_key, correlation_id
                """, (rs, index) -> new Intent(rs.getObject("user_id", UUID.class),
                rs.getObject("idempotency_key", UUID.class), rs.getObject("correlation_id", UUID.class)), state, reason, userId)
                .forEach(intent -> record(intent, state, reason));
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public boolean isEligible(UUID userId) {
        return Integer.valueOf(1).equals(jdbc.queryForObject("""
                SELECT count(*) FROM identity.user_account
                WHERE user_id = ? AND role = 'INVESTOR' AND account_status = 'ACTIVE'
                """, Integer.class, userId));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int reconcileInterrupted() {
        var interrupted = jdbc.query("""
                UPDATE identity.wallet_provisioning
                SET state = 'RECONCILIATION_REQUIRED', reason = 'INTERRUPTED', updated_at = CURRENT_TIMESTAMP
                WHERE state = 'IN_FLIGHT' AND updated_at < CURRENT_TIMESTAMP - INTERVAL '1 minute'
                RETURNING user_id, idempotency_key, correlation_id
                """, (rs, index) -> new Intent(rs.getObject("user_id", UUID.class),
                rs.getObject("idempotency_key", UUID.class), rs.getObject("correlation_id", UUID.class)));
        interrupted.forEach(intent -> record(intent, "RECONCILIATION_REQUIRED", "INTERRUPTED"));
        return interrupted.size();
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public List<UUID> pending() {
        return jdbc.query("""
                SELECT user_id FROM identity.wallet_provisioning
                WHERE state = 'PENDING' ORDER BY created_at LIMIT 20
                """, (rs, index) -> rs.getObject("user_id", UUID.class));
    }

    public record Intent(UUID userId, UUID idempotencyKey, UUID correlationId) { }

    private void record(Intent intent, String state, String reason) {
        audit.record(new AuditEventCommand("service", null, "wallet-provisioning." + state.toLowerCase(java.util.Locale.ROOT),
                "wallet_provisioning", intent.userId(), "RECONCILIATION_REQUIRED".equals(state) ? "FAILURE" : "SUCCESS",
                reason, intent.correlationId(), intent.correlationId().toString(), intent.correlationId().toString(),
                Map.of(), Map.of("state", state), Map.of("source", "registration", "idempotencyKey", intent.idempotencyKey().toString()),
                Instant.now()));
    }
}
