package com.stockastic.identity.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.UUID;

import com.stockastic.identity.entity.RefreshSessionEntity;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Lock;

class RefreshSessionRepositoryTest {

    @Test
    void rootAndSuccessorPreserveOneFamilyAndAbsoluteExpiry() {
        Instant issuedAt = Instant.parse("2026-09-25T10:00:00Z");
        Instant expiresAt = Instant.parse("2026-10-25T10:00:00Z");
        RefreshSessionEntity root = new RefreshSessionEntity(
                UUID.randomUUID(), UUID.randomUUID(), "a".repeat(64), issuedAt, expiresAt);
        RefreshSessionEntity successor = RefreshSessionEntity.successor(
                UUID.randomUUID(), root, "b".repeat(64), issuedAt.plusSeconds(30));

        root.rotateTo(successor, issuedAt.plusSeconds(30));

        assertThat(root.getFamilyId()).isEqualTo(root.getSessionId());
        assertThat(successor.getFamilyId()).isEqualTo(root.getFamilyId());
        assertThat(successor.getExpiresAt()).isEqualTo(expiresAt);
        assertThat(successor.getRotatedFromSessionId()).isEqualTo(root.getSessionId());
        assertThat(root.getReplacedBySessionId()).isEqualTo(successor.getSessionId());
        assertThat(root.isRefreshableAt(expiresAt)).isFalse();
    }

    @Test
    void repositoryUsesAPessimisticWriteLockAndExposesFamilyRevocation() throws Exception {
        Method lookup = RefreshSessionRepository.class
                .getMethod("findByTokenHashForUpdate", String.class);
        assertThat(lookup.getAnnotation(Lock.class)).isNotNull();
        assertThat(RefreshSessionRepository.class.getMethod(
                "revokeActiveFamily", UUID.class, Instant.class)).isNotNull();
    }
}
