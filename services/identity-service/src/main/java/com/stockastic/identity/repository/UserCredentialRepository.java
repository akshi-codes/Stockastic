package com.stockastic.identity.repository;

import java.util.UUID;

import com.stockastic.identity.entity.UserCredentialEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserCredentialRepository extends JpaRepository<UserCredentialEntity, UUID> {
    void deleteByUserId(UUID userId);
}
