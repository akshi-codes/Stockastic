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
@Table(name = "failed_login_attempt")
@Getter
@NoArgsConstructor
public class FailedLoginAttemptEntity {
    @Id @Column(name = "attempt_id", nullable = false, updatable = false) private UUID attemptId;
    @Column(name = "identifier_fingerprint", nullable = false, length = 64) private String identifierFingerprint;
    @Column(name = "client_source_fingerprint", nullable = false, length = 64) private String clientSourceFingerprint;
    @Column(name = "attempted_at", nullable = false, updatable = false) private Instant attemptedAt;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    public FailedLoginAttemptEntity(UUID attemptId, String identifierFingerprint, String clientSourceFingerprint, Instant attemptedAt, Instant expiresAt) {
        this.attemptId = attemptId; this.identifierFingerprint = identifierFingerprint; this.clientSourceFingerprint = clientSourceFingerprint; this.attemptedAt = attemptedAt; this.expiresAt = expiresAt;
    }
}
