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
@Table(name = "registration_consent")
@Getter
@NoArgsConstructor
public class RegistrationConsentEntity {
    @Id
    @Column(name = "consent_id", nullable = false, updatable = false)
    private UUID consentId;
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;
    @Column(name = "consent_type", nullable = false, updatable = false, length = 64)
    private String consentType;
    @Column(name = "document_version", nullable = false, updatable = false, length = 64)
    private String documentVersion;
    @Column(name = "accepted_at", nullable = false, updatable = false)
    private Instant acceptedAt;

    public RegistrationConsentEntity(UUID consentId, UUID userId, String consentType, String documentVersion) {
        this.consentId = consentId;
        this.userId = userId;
        this.consentType = consentType;
        this.documentVersion = documentVersion;
        this.acceptedAt = Instant.now();
    }
}
