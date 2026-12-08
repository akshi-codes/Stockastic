package com.stockastic.identity.config;

import java.util.UUID;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.util.StringUtils;
import com.nimbusds.jose.jwk.source.JWKSource;

@Configuration
@ConditionalOnProperty(name = "security.jwt.enabled", havingValue = "true")
public class JwtIssuerConfig {

    @Bean
    RSAKey jwtSigningKey(JwtIssuerProperties properties) throws Exception {
        if (StringUtils.hasText(properties.signingJwk())) {
            return RSAKey.parse(properties.signingJwk());
        }
        if (!properties.allowEphemeralSigning()) {
            throw new IllegalStateException("JWT_SIGNING_JWK is required outside the local profile");
        }
        return new RSAKeyGenerator(2048)
                .keyID("stockastic-dev-" + UUID.randomUUID())
                .generate();
    }

    @Bean
    JWKSource<SecurityContext> jwkSource(RSAKey signingKey) {
        return (selector, context) -> selector.select(new JWKSet(signingKey));
    }

    @Bean
    JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
        return new NimbusJwtEncoder(jwkSource);
    }

}
