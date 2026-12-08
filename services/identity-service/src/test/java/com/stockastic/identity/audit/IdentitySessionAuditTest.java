package com.stockastic.identity.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.stockastic.identity.service.SessionMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class IdentitySessionAuditTest {
    @Test
    void currentUserMetricsHaveOneStableNameAndBoundedLabels() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        SessionMetrics metrics = new SessionMetrics(registry);
        metrics.currentUser("success", "none");
        metrics.currentUser("unauthorized", "missing_account");
        metrics.currentUser("forbidden", "account_denied");
        metrics.currentUser("failure", "dependency");
        assertThat(registry.find("identity.current_user.read").counters()).hasSize(4);
        assertThatThrownBy(() -> metrics.currentUser("failure", "raw exception or identifier"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void versionedActionNamesRemainStableAndCredentialFree() {
        assertThat(AuditAction.SESSION_REFRESH_SUCCEEDED.value()).isEqualTo("session.refresh.succeeded");
        assertThat(AuditAction.SESSION_REFRESH_REPLAYED.value()).isEqualTo("session.refresh.replayed");
        assertThat(AuditAction.CURRENT_USER_READ_SUCCEEDED.value()).isEqualTo("current-user.read.succeeded");
        assertThat(java.util.Arrays.stream(AuditAction.values()).map(AuditAction::value))
                .noneMatch(value -> value.matches(".*(token|cookie|authorization|password|hash).*"));
    }
}
