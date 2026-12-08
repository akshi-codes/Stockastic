package com.stockastic.tradingservice.config;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigJwtContractTest {

    private static final String ISSUER = "http://gateway.example.test:8080";
    private static final String AUDIENCE = "stockastic";

    @Test
    void acceptsTheIdentityServiceUserTokenContract() {
        SecurityProperties.Jwt properties = new SecurityProperties.Jwt(
                true,
                ISSUER,
                ISSUER + "/.well-known/jwks.json",
                AUDIENCE);

        OAuth2TokenValidatorResult result = SecurityConfig.jwtValidator(properties)
                .validate(identityToken(ISSUER, AUDIENCE));

        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void mapsIdentityRoleAndScopeClaimsToTradingAuthorities() {
        assertThat(SecurityConfig.authorities(identityToken(ISSUER, AUDIENCE)))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_INVESTOR", "SCOPE_USER");
    }

    @Test
    void rejectsTokensIssuedForAnotherBoundary() {
        SecurityProperties.Jwt properties = new SecurityProperties.Jwt(
                true,
                ISSUER,
                ISSUER + "/.well-known/jwks.json",
                AUDIENCE);

        assertThat(SecurityConfig.jwtValidator(properties)
                .validate(identityToken("http://localhost:8080", AUDIENCE))
                .hasErrors()).isTrue();
        assertThat(SecurityConfig.jwtValidator(properties)
                .validate(identityToken(ISSUER, "another-audience"))
                .hasErrors()).isTrue();
    }

    @Test
    void failsFastWhenJwtValidationIsEnabledWithoutItsContract() {
        assertThatThrownBy(() -> new SecurityProperties.Jwt(true, null, null, AUDIENCE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JWT_ISSUER_URI or JWT_JWK_SET_URI");
        assertThatThrownBy(() -> new SecurityProperties.Jwt(true, ISSUER, null, " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JWT_AUDIENCE");
    }

    private Jwt identityToken(String issuer, String audience) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("6e0f20ed-3dc6-462b-9ea9-c692782c5ccc")
                .issuer(issuer)
                .audience(List.of(audience))
                .issuedAt(now.minusSeconds(30))
                .expiresAt(now.plusSeconds(600))
                .claim("role", "INVESTOR")
                .claim("roles", List.of("INVESTOR"))
                .claim("scope", "user")
                .build();
    }
}
