package com.stockastic.identity.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "refresh_session")
@Getter
@NoArgsConstructor
public class RefreshSessionEntity {
    @Id @Column(name = "session_id", nullable = false, updatable = false) private UUID sessionId;
    @Column(name = "family_id", nullable = false, updatable = false) private UUID familyId;
    @Column(name = "user_id", nullable = false, updatable = false) private UUID userId;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64) private String tokenHash;
    @Column(name = "issued_at", nullable = false, updatable = false) private Instant issuedAt;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "revoked_at") private Instant revokedAt;
    @Column(name = "rotated_at") private Instant rotatedAt;
    @Column(name = "rotated_from_session_id", updatable = false) private UUID rotatedFromSessionId;
    @Column(name = "replaced_by_session_id") private UUID replacedBySessionId;

    public RefreshSessionEntity(UUID sessionId, UUID userId, String tokenHash, Instant issuedAt, Instant expiresAt) {
        this(sessionId, sessionId, userId, tokenHash, issuedAt, expiresAt, null);
    }

    private RefreshSessionEntity(
            UUID sessionId,
            UUID familyId,
            UUID userId,
            String tokenHash,
            Instant issuedAt,
            Instant expiresAt,
            UUID rotatedFromSessionId) {
        this.sessionId = sessionId;
        this.familyId = familyId;
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
        this.rotatedFromSessionId = rotatedFromSessionId;
    }

    public static RefreshSessionEntity successor(
            UUID sessionId,
            RefreshSessionEntity predecessor,
            String tokenHash,
            Instant issuedAt) {
        return new RefreshSessionEntity(sessionId, predecessor.familyId, predecessor.userId, tokenHash,
                issuedAt, predecessor.expiresAt, predecessor.sessionId);
    }

    public boolean isRefreshableAt(Instant now) {
        return revokedAt == null && rotatedAt == null && replacedBySessionId == null && now.isBefore(expiresAt);
    }

    public boolean wasRotated() {
        return rotatedAt != null || replacedBySessionId != null;
    }

    public void rotateTo(RefreshSessionEntity successor, Instant when) {
        if (wasRotated() || revokedAt != null) {
            throw new IllegalStateException("Refresh session is not active");
        }
        if (!familyId.equals(successor.familyId)
                || !sessionId.equals(successor.rotatedFromSessionId)
                || !expiresAt.equals(successor.expiresAt)) {
            throw new IllegalArgumentException("Successor does not preserve refresh family lineage");
        }
        rotatedAt = when;
        replacedBySessionId = successor.sessionId;
    }

    public void revoke(Instant when) {
        if (revokedAt == null) {
            revokedAt = when;
        }
    }
}
