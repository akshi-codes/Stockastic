package com.stockastic.portfolio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "EUREKA_INSTANCE_IP_ADDRESS=127.0.0.1",
        "EUREKA_INSTANCE_HOSTNAME=localhost",
        "EUREKA_INSTANCE_ID=portfolio-service:8084",
        "EUREKA_ENABLED=false",
        "DISCOVERY_ENABLED=false",
        "JWT_ENABLED=false",
        "GATEWAY_ONLY_ENFORCED=false"
})
@ActiveProfiles("local")
class PortfolioServiceLocalSmokeTest {

    @Autowired
    private Environment environment;

    @Test
    void startsWithoutPostgresql() {
    }

    @Test
    void localProfileUsesSharedJwtAndDiscoveryDefaults() {
        assertThat(environment.getProperty("eureka.client.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("spring.cloud.discovery.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("app.security.jwt.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("app.gateway.only.enforced", Boolean.class)).isFalse();
    }
}
