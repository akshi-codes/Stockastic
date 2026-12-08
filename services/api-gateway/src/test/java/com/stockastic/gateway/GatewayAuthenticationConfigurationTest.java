package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.stockastic.gateway.config.GatewayServiceIdentityProperties;
import com.stockastic.gateway.config.InternalServiceAuthenticationProperties;
import com.stockastic.gateway.config.JwtProperties;
import org.junit.jupiter.api.Test;

class GatewayAuthenticationConfigurationTest {

    @Test
    void enabledJwtRequiresAKeySource() {
        assertThatThrownBy(() -> new JwtProperties(true, "", "", "stockastic"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI");
    }

    @Test
    void enabledJwtRequiresAnAudience() {
        assertThatThrownBy(() -> new JwtProperties(true, "https://issuer.example", "", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT_ENABLED=true requires JWT_AUDIENCE");
    }

    @Test
    void enabledGatewayIdentityRequiresAnExternalToken() {
        assertThatThrownBy(() -> new GatewayServiceIdentityProperties(
                true,
                "X-Gateway-Request",
                "api-gateway",
                ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("GATEWAY_REQUEST_TOKEN is required when Gateway service identity is enabled");
    }

    @Test
    void enabledInternalAuthRequiresAClientSecret() {
        assertThatThrownBy(() -> new InternalServiceAuthenticationProperties(
                true,
                "X-Internal-Service-Token",
                "lb://identity-service/internal/v1/identity/token",
                "api-gateway",
                "",
                java.time.Duration.ofSeconds(3),
                java.time.Duration.ofSeconds(5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("INTERNAL_CLIENT_SECRET is required when internal auth is enabled");
    }
}
