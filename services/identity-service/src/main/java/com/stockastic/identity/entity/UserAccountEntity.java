package com.stockastic.identity.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_account")
@Getter
@NoArgsConstructor
public class UserAccountEntity {
    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;
    @Column(name = "email_normalized", nullable = false, unique = true, length = 320)
    private String emailNormalized;
    @Column(name = "mobile_normalized", nullable = false, unique = true, length = 16)
    private String mobileNormalized;
    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;
    @Column(nullable = false, length = 32)
    private String role;
    @Column(name = "account_status", nullable = false, length = 32)
    private String accountStatus;
    @Column(name = "kyc_status", nullable = false, length = 32)
    private String kycStatus;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UserAccountEntity(UUID userId, String emailNormalized, String mobileNormalized, String fullName) {
        this.userId = userId;
        this.emailNormalized = emailNormalized;
        this.mobileNormalized = mobileNormalized;
        this.fullName = fullName;
        this.role = "INVESTOR";
        this.accountStatus = "ACTIVE";
        this.kycStatus = "NOT_SUBMITTED";
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
