package com.stockastic.identity.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class AuditRedactorTest {
    private final AuditRedactor redactor = new AuditRedactor();

    @Test
    void retainsOnlySharedAllowlistedValues() {
        assertThat(redactor.state(Map.of("status", "ACTIVE", "password", "secret"))).containsExactly(Map.entry("status", "ACTIVE"));
        assertThat(redactor.metadata(Map.of("channel", "gateway", "accessToken", "token", "username", "person@example.test")))
                .containsExactly(Map.entry("channel", "gateway"));
    }
}
