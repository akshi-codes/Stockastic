package com.stockastic.identity.repository;

import java.util.UUID;
import java.util.Optional;

import com.stockastic.identity.entity.UserAccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccountEntity, UUID> {
    boolean existsByEmailNormalized(String emailNormalized);
    boolean existsByMobileNormalized(String mobileNormalized);
    long countByEmailNormalized(String emailNormalized);
    Optional<UserAccountEntity> findByEmailNormalized(String emailNormalized);
    Optional<UserAccountEntity> findByMobileNormalized(String mobileNormalized);
}
