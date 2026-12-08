package com.stockastic.tradingservice.config;

import com.stockastic.tradingservice.eligibility.EligibilityGuard;
import com.stockastic.tradingservice.eligibility.EligibilityGuardImpl;
import com.stockastic.tradingservice.eligibility.IdentityEligibilityDecision;
import com.stockastic.tradingservice.eligibility.StockEligibilityDecision;
import com.stockastic.tradingservice.integration.DependencyUnavailableException;
import com.stockastic.tradingservice.integration.InternalServiceTokenProvider;
import com.stockastic.tradingservice.dto.response.OrderPreviewResponse;
import com.stockastic.tradingservice.integration.identity.IdentityEligibilityClient;
import com.stockastic.tradingservice.integration.identity.IdentityEligibilityHttpClient;
import com.stockastic.tradingservice.integration.marketdata.MarketStockEligibilityClient;
import com.stockastic.tradingservice.integration.marketdata.MarketStockEligibilityHttpClient;
import com.stockastic.tradingservice.security.AuthenticatedSubjectResolver;
import com.stockastic.tradingservice.security.VerifiedAuthenticatedSubjectResolver;
import com.stockastic.tradingservice.service.OrderPreviewPolicy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Configuration
@EnableConfigurationProperties(EligibilityClientProperties.class)
public class EligibilityWiringConfiguration {

    @Bean
    AuthenticatedSubjectResolver authenticatedSubjectResolver() {
        return new VerifiedAuthenticatedSubjectResolver();
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.trading.eligibility.mock-mode", havingValue = "true")
    IdentityEligibilityClient mockIdentityEligibilityClient() {
        return (subject, metadata) -> new IdentityEligibilityDecision(
                subject.userId(), "INVESTOR", "ACTIVE", "APPROVED", true, false, null, Instant.now());
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.trading.eligibility.mock-mode", havingValue = "true")
    MarketStockEligibilityClient mockMarketStockEligibilityClient() {
        return (stockId, metadata) -> new StockEligibilityDecision(
                stockId, true, true, true, true, null, Instant.now(), "LIVE");
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.trading.eligibility.mock-mode", havingValue = "false", matchIfMissing = true)
    InternalServiceTokenProvider unavailableInternalServiceTokenProvider() {
        return targetService -> {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.UNAUTHORIZED_CALLER);
        };
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.trading.eligibility.mock-mode", havingValue = "false", matchIfMissing = true)
    IdentityEligibilityClient identityEligibilityHttpClient(RestClient.Builder builder,
                                                             EligibilityClientProperties properties,
                                                             InternalServiceTokenProvider tokenProvider) {
        return new IdentityEligibilityHttpClient(builder, properties, tokenProvider);
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.trading.eligibility.mock-mode", havingValue = "false", matchIfMissing = true)
    MarketStockEligibilityClient marketStockEligibilityHttpClient(RestClient.Builder builder,
                                                                   EligibilityClientProperties properties,
                                                                   InternalServiceTokenProvider tokenProvider) {
        return new MarketStockEligibilityHttpClient(builder, properties, tokenProvider);
    }

    @Bean
    EligibilityGuard eligibilityGuard(AuthenticatedSubjectResolver subjectResolver,
                                      IdentityEligibilityClient identityClient,
                                      MarketStockEligibilityClient marketDataClient) {
        return new EligibilityGuardImpl(subjectResolver, identityClient, marketDataClient);
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.trading.eligibility.mock-mode", havingValue = "true")
    OrderPreviewPolicy mockOrderPreviewPolicy() {
        return (request, evaluation) -> new OrderPreviewResponse(
                request.stockId(), null, request.orderSide(), request.orderType(), request.quantity(), "INR",
                null, null, BigDecimal.ZERO, null, null, "UNKNOWN",
                List.of("LOCAL_PREVIEW_POLICY_FIXTURE"), Instant.now());
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.trading.eligibility.mock-mode", havingValue = "false", matchIfMissing = true)
    OrderPreviewPolicy unavailableOrderPreviewPolicy() {
        return (request, evaluation) -> {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.UNAVAILABLE);
        };
    }
}
