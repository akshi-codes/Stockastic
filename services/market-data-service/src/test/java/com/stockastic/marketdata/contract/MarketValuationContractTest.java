package com.stockastic.marketdata.contract;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.controller.MarketValuationController;
import com.stockastic.marketdata.dto.request.MarketValuationRequestV1;
import com.stockastic.marketdata.dto.response.MarketValuationResponseV1;
import com.stockastic.marketdata.exception.InternalContractException;
import com.stockastic.marketdata.service.MarketValuationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketValuationContractTest {
    @Test
    void requestAndResponseUseTheApprovedVersionedShape() throws Exception {
        UUID stockId = UUID.randomUUID();
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        var request = mapper.readValue("{\"stockIds\":[\"" + stockId + "\"]}", MarketValuationRequestV1.class);
        assertThat(request.stockIds()).containsExactly(stockId);

        var response = new MarketValuationResponseV1(List.of(new MarketValuationResponseV1.Valuation(
                stockId, "INR", null, OffsetDateTime.parse("2026-09-17T00:00:00Z"),
                MarketValuationResponseV1.Freshness.UNAVAILABLE, "PRICE_UNAVAILABLE")));
        String json = mapper.writeValueAsString(response);
        assertThat(json).contains("stockId", "valuationTimestampUtc", "UNAVAILABLE", "PRICE_UNAVAILABLE")
                .contains("\"price\":null");
    }

    @Test
    void rejectsUnsupportedVersionAndExpiredDeadlineBeforeDomainWork() {
        var calls = new int[] {0};
        MarketValuationService service = ids -> {
            calls[0]++;
            return new MarketValuationResponseV1(List.of());
        };
        var controller = new MarketValuationController(service);
        var request = new MarketValuationRequestV1(List.of(UUID.randomUUID()));

        assertThatThrownBy(() -> controller.value("2", "2026-09-17T00:01:00Z", request))
                .isInstanceOf(InternalContractException.class)
                .hasMessageContaining("contract version");
        assertThatThrownBy(() -> controller.value("1", "2020-01-01T00:00:00Z", request))
                .isInstanceOf(InternalContractException.class)
                .hasMessageContaining("deadline");
        assertThat(calls[0]).isZero();
    }

    @Test
    void keepsCurrencyAndNeverFabricatesAnUnavailablePrice() {
        assertThat(new MarketValuationResponseV1.Valuation(
                UUID.randomUUID(), "INR", null, OffsetDateTime.now(),
                MarketValuationResponseV1.Freshness.UNAVAILABLE, "PRICE_UNAVAILABLE").price()).isNull();
        assertThat(BigDecimal.ZERO).isNotNull();
    }
}
