package com.stockastic.marketdata.contract;

import com.stockastic.marketdata.constants.QuoteErrorConstants;
import com.stockastic.marketdata.dto.response.QuoteResponse;
import com.stockastic.marketdata.dto.response.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Arrays;
import java.util.List;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.stockastic.marketdata.dto.response.QuoteFreshness;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Quote API contract fixtures prepared before the controller is introduced.
 * T033 wires these route and envelope expectations to MockMvc responses.
 *
 * @author Stockastic Team
 * @version 1.0
 */
class QuoteApiContractTest {
    static final String QUOTE_ROUTE = "/api/v1/market/quotes/{symbol}";
    static final String CORRELATION_HEADER = "X-Correlation-Id";
    static final String FIXTURE_CORRELATION_ID = "quote-contract-correlation-id";

    @Test
    void preparesThePublicGatewayQuoteRequestFixture() {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(QUOTE_ROUTE, "RELIANCE.NS")
                .header(CORRELATION_HEADER, FIXTURE_CORRELATION_ID);

        assertThat(request.buildRequest(null).getRequestURI()).isEqualTo("/api/v1/market/quotes/RELIANCE.NS");
        assertThat(request.buildRequest(null).getHeader(CORRELATION_HEADER)).isEqualTo(FIXTURE_CORRELATION_ID);
    }

    @Test
    void fixesTheV1ResponseAndSafeErrorEnvelopeVocabulary() {
        List<String> responseFields = Arrays.stream(QuoteResponse.class.getRecordComponents())
                .map(component -> component.getName())
                .toList();

        assertThat(responseFields).containsExactly(
                "stockId", "symbol", "name", "currency", "market", "lastPrice", "changeAmount", "changePercent",
                "open", "high", "low", "previousClose", "volume", "marketStatus", "providerTimestampUtc",
                "freshness");
        assertThat(List.of(QuoteErrorConstants.INVALID_SYMBOL, QuoteErrorConstants.STOCK_NOT_FOUND,
                QuoteErrorConstants.MALFORMED_PROVIDER_RESPONSE, QuoteErrorConstants.PROVIDER_UNAVAILABLE,
                QuoteErrorConstants.MARKET_DATA_UNAVAILABLE, QuoteErrorConstants.QUOTE_REFRESH_TIMEOUT))
                .doesNotHaveDuplicates();
        assertThat(Arrays.stream(ApiErrorResponse.class.getRecordComponents()).map(component -> component.getName()).toList())
                .startsWith("timestamp", "status", "code");
    }

    @Test
    void fixesDegradedResponseMappingsAndRetryability() {
        assertThat(new ApiErrorResponse(QuoteErrorConstants.MALFORMED_PROVIDER_RESPONSE,
                "The market-data provider returned invalid data.", FIXTURE_CORRELATION_ID, List.of(), false))
                .extracting(ApiErrorResponse::code, ApiErrorResponse::retryable)
                .containsExactly(QuoteErrorConstants.MALFORMED_PROVIDER_RESPONSE, false);
        assertThat(List.of(QuoteErrorConstants.PROVIDER_UNAVAILABLE, QuoteErrorConstants.MARKET_DATA_UNAVAILABLE,
                QuoteErrorConstants.QUOTE_REFRESH_TIMEOUT)).allSatisfy(code ->
                assertThat(new ApiErrorResponse(code, "Retryable", FIXTURE_CORRELATION_ID, List.of(), true).retryable()).isTrue());
    }

    @Test
    void preservesStaleTimestampAndExplicitNullsForUnavailable200Responses() {
        Instant source = Instant.parse("2026-09-29T05:50:00Z");
        QuoteResponse stale = new QuoteResponse(UUID.randomUUID(), "RELIANCE.NS", "Reliance Industries", "INR",
                "NSE", new BigDecimal("2921.45"), BigDecimal.ONE, BigDecimal.ONE, null, null, null, null, null, "OPEN", source, QuoteFreshness.STALE);
        QuoteResponse unavailable = new QuoteResponse(UUID.randomUUID(), "RELIANCE.NS", "Reliance Industries", "INR",
                "NSE", null, null, null, null, null, null, null, null, "UNKNOWN", null, QuoteFreshness.UNAVAILABLE);

        assertThat(stale.providerTimestampUtc()).isEqualTo(source);
        assertThat(unavailable).extracting(QuoteResponse::lastPrice, QuoteResponse::changeAmount,
                QuoteResponse::providerTimestampUtc, QuoteResponse::freshness)
                .containsExactly(null, null, null, QuoteFreshness.UNAVAILABLE);
    }
}
