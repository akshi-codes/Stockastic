package com.stockastic.identity.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.stockastic.identity.config.InternalServiceAuthenticationProperties;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class JwtIssuerController {
    private static final Map<String, List<String>> SERVICE_PERMISSIONS = Map.of(
            "trading-service", List.of("portfolio.reservations.funds.reserve"));

    private final InternalServiceAuthenticationProperties internalProperties;
    private final JwtEncoder jwtEncoder;
    private final RSAKey signingKey;

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        return new JWKSet(signingKey.toPublicJWK()).toJSONObject();
    }

    /** Issues a short-lived service token for authenticated internal REST calls. */
    @PostMapping("/internal/v1/identity/token")
    public ResponseEntity<?> serviceToken(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        if (!internalProperties.enabled()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("code", "NOT_FOUND", "message", "The requested resource was not found."));
        }

        ServiceCredentials credentials = parseBasicCredentials(authorization);
        String expectedSecret = credentials == null
                ? null
                : internalProperties.clientSecrets().get(credentials.clientId());
        if (credentials == null || !constantTimeMatches(credentials.clientSecret(), expectedSecret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.WWW_AUTHENTICATE, "Basic")
                    .body(Map.of("code", "UNAUTHORIZED", "message", "Service authentication is required."));
        }

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(internalProperties.tokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(internalProperties.issuerUri())
                .subject(credentials.clientId())
                .audience(List.of(internalProperties.audience()))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("token_type", "service")
                .claim("service_name", credentials.clientId())
                .claim("scope", "internal")
                .claim("permissions", SERVICE_PERMISSIONS.getOrDefault(credentials.clientId(), List.of()))
                .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).keyId(signingKey.getKeyID()).build(), claims)).getTokenValue();
        return ResponseEntity.ok(new TokenResponse(token, "Bearer", internalProperties.tokenTtl().toSeconds()));
    }

    private boolean constantTimeMatches(String supplied, String expected) {
        if (supplied == null || expected == null) {
            return false;
        }
        return MessageDigest.isEqual(
                supplied.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }

    private ServiceCredentials parseBasicCredentials(String authorization) {
        if (authorization == null || !authorization.startsWith("Basic ")) {
            return null;
        }
        try {
            String decoded = new String(
                    Base64.getDecoder().decode(authorization.substring("Basic ".length())),
                    StandardCharsets.UTF_8);
            int separator = decoded.indexOf(':');
            if (separator <= 0) {
                return null;
            }
            return new ServiceCredentials(decoded.substring(0, separator), decoded.substring(separator + 1));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private record ServiceCredentials(String clientId, String clientSecret) { }

    public record TokenResponse(
            String access_token,
            String token_type,
            long expires_in) { }
}
