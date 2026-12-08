package com.stockastic.portfolio.contract;

import com.stockastic.portfolio.client.MarketDataValuationClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarketDataValuationClientContractTest {
    @Test
    void buildsOnlyTheApprovedReadHeaders() {
        var headers = new MarketDataValuationClient.RequestHeaders(
                "token-is-never-logged", "corr-1", "2026-09-17T00:01:00Z", "1").asHttpHeaders();
        assertThat(headers.getFirst("X-Internal-Service-Token")).isEqualTo("token-is-never-logged");
        assertThat(headers.getFirst("X-Correlation-Id")).isEqualTo("corr-1");
        assertThat(headers.getFirst("X-Deadline-At")).isEqualTo("2026-09-17T00:01:00Z");
        assertThat(headers.getFirst("Contract-Version")).isEqualTo("1");
        assertThat(headers.get("X-Idempotency-Key")).isNull();
    }
}
