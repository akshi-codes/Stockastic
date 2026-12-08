package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@SpringBootTest(properties = {
        "stockastic.security.internal.enabled=true",
        "INTERNAL_CLIENT_SECRET_API_GATEWAY=gateway-secret",
        "INTERNAL_CLIENT_SECRET_MARKET_DATA=market-data-secret",
        "INTERNAL_CLIENT_SECRET_TRADING=trading-secret",
        "INTERNAL_CLIENT_SECRET_PORTFOLIO=portfolio-secret",
        "logging.structured.format.console=logstash",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("local")
class JwtIssuerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RSAKey signingKey;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publishesPublicJwks() throws Exception {
        mockMvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }

    @Test
    void issuesSignedServiceTokenForConfiguredClient() throws Exception {
        mockMvc.perform(post("/internal/v1/identity/token")
                        .header(HttpHeaders.AUTHORIZATION, basic("api-gateway", "gateway-secret")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isString())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andExpect(jsonPath("$.expires_in").value(60));
    }

    @Test
    void grantsFundReservationOnlyToTradingService() throws Exception {
        var decoder = NimbusJwtDecoder.withPublicKey(signingKey.toRSAPublicKey()).build();
        for (String clientId : java.util.List.of("api-gateway", "market-data-service", "portfolio-service", "trading-service")) {
            String secret = switch (clientId) {
                case "api-gateway" -> "gateway-secret";
                case "market-data-service" -> "market-data-secret";
                case "portfolio-service" -> "portfolio-secret";
                default -> "trading-secret";
            };
            String response = mockMvc.perform(post("/internal/v1/identity/token")
                            .header(HttpHeaders.AUTHORIZATION, basic(clientId, secret)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String token = objectMapper.readTree(response).path("access_token").asText();
            var jwt = decoder.decode(token);
            assertThat(jwt.getSubject()).isEqualTo(clientId);
            assertThat(jwt.getClaimAsString("service_name")).isEqualTo(clientId);
            assertThat(jwt.getClaimAsStringList("permissions"))
                    .containsExactlyElementsOf("trading-service".equals(clientId)
                            ? java.util.List.of("portfolio.reservations.funds.reserve")
                            : java.util.List.of());
        }
    }

    @Test
    void rejectsUnknownOrInvalidServiceCredentials() throws Exception {
        mockMvc.perform(post("/internal/v1/identity/token")
                        .header(HttpHeaders.AUTHORIZATION, basic("api-gateway", "wrong-secret")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Basic"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private String basic(String username, String password) {
        return "Basic " + java.util.Base64.getEncoder().encodeToString(
                (username + ":" + password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
