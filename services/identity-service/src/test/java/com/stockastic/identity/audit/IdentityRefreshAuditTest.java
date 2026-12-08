package com.stockastic.identity.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.stockastic.identity.service.SessionMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class IdentityRefreshAuditTest {
    @Test
    void publishesOnlyTheExactBoundedRefreshMetricContract() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        SessionMetrics metrics = new SessionMetrics(registry);
        metrics.refresh("success", "none");
        metrics.refresh("rejected", "expired");
        metrics.refresh("replay", "reused");
        metrics.refresh("failure", "dependency");

        assertThat(registry.find("identity.session.refresh").counters()).hasSize(4);
        assertThat(registry.find("identity.session.refresh").tags("outcome", "replay", "reason", "reused").counter().count())
                .isEqualTo(1.0);
        assertThatThrownBy(() -> metrics.refresh("user-123", "exception text"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
