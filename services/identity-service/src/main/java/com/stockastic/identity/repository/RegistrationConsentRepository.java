package com.stockastic.identity.repository;

import java.util.UUID;

import com.stockastic.identity.entity.RegistrationConsentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationConsentRepository extends JpaRepository<RegistrationConsentEntity, UUID> {
    long countByUserId(UUID userId);
    void deleteByUserId(UUID userId);
}
