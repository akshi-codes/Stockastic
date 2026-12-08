package com.stockastic.marketdata;

import com.stockastic.marketdata.config.MarketDataProperties;

/**
 * Explicit test configuration for tests that construct MarketDataProperties
 * without starting the Spring application context.
 */
public final class TestMarketDataProperties {
    private TestMarketDataProperties() {
    }

    public static MarketDataProperties configured() {
        MarketDataProperties properties = new MarketDataProperties();

        properties.getService().setName("market-data-service");
        properties.getService().setDisplayName("Market Data Service");
        properties.getService().setOwnedSchema("market_data");
        properties.getService().setResponsibilities("Stock master and market data");

        properties.getGateway().setBaseUrl("http://localhost:8080");
        properties.getGateway().setPublicAccess("gateway-only");

        properties.getSecurity().getJwt().setEnabled(false);
        properties.getSecurity().getJwt().setAudience("stockastic");
        properties.getSecurity().getGatewayIdentity().setEnabled(false);
        properties.getSecurity().getGatewayIdentity().setHeaderName("X-Gateway-Request");
        properties.getSecurity().getGatewayIdentity().setServiceName("api-gateway");

        properties.getCors().setAllowedOrigins("http://localhost:8080");

        properties.getProvider().setEnabled(false);

        properties.getFile().setEnabled(false);
        properties.getFile().setImageDirectory("./var/market-data/images");

        properties.getRateLimit().setEnabled(false);
        properties.getRateLimit().setRequestsPerMinute(60);
        properties.getRateLimit().setBurstCapacity(20);

        properties.getSchedule().setEnabled(false);
        properties.getSchedule().setPriceRefreshCron("0 */5 * * * *");

        properties.getDiscovery().setEnabled(false);
        properties.getDiscovery().setEurekaUrl("http://localhost:8761/eureka/");
        properties.getDiscovery().setInstanceId("market-data-service:8082");

        properties.getObservability().setCorrelationHeader("X-Correlation-Id");
        properties.getObservability().setStructuredLogging(true);

        properties.getWebsocket().setPricePath("/ws/v1/market/prices");
        properties.getWebsocket().setNativeSupport(true);

        properties.getImporter().setEnabled(false);
        properties.getImporter().setSource("classpath:stock-catalog/stock-universe-200.json");
        properties.getImporter().setApprovedProvider("yahoo");
        properties.getImporter().setInitialCatalogSize(200);
        properties.getImporter().getProcessing().setBatchSize(50);
        properties.getImporter().getProcessing().setRowTimeoutSeconds(30);

        return properties;
    }
}
