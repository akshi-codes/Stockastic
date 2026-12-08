package com.stockastic.identity.repository;

import java.time.Instant;
import java.util.UUID;

import com.stockastic.identity.entity.FailedLoginAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailedLoginAttemptRepository extends JpaRepository<FailedLoginAttemptEntity, UUID> {
    long countByIdentifierFingerprintAndClientSourceFingerprintAndAttemptedAtAfter(String identifierFingerprint, String clientSourceFingerprint, Instant attemptedAt);
}
