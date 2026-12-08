package com.stockastic.gateway.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.util.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import com.stockastic.gateway.error.GatewayResponseWriter;

import reactor.core.publisher.Flux;

@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
public class GatewaySecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            JwtProperties jwtProperties,
            org.springframework.web.cors.reactive.CorsConfigurationSource corsConfigurationSource,
            GatewayResponseWriter responseWriter) {
        http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint((exchange, exception) -> {
                            exchange.getResponse().getHeaders()
                                    .set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                            return responseWriter.write(
                                    exchange,
                                    HttpStatus.UNAUTHORIZED,
                                    "UNAUTHORIZED",
                                    "Authentication is required.",
                                    false);
                        })
                        .accessDeniedHandler((exchange, exception) -> responseWriter.write(
                                exchange,
                                HttpStatus.FORBIDDEN,
                                "FORBIDDEN",
                                "You are not authorized to access this resource.",
                                false)))
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/actuator/health/**", "/actuator/info", "/.well-known/jwks.json", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .pathMatchers("/api/v1/identity/auth/register",
                                "/api/v1/identity/auth/registration-policy",
                                "/api/v1/identity/auth/registration-status",
                                "/api/v1/identity/auth/login",
                                "/api/v1/market/stocks",
                                "/api/v1/identity/auth/refresh").permitAll()
                        .pathMatchers("/api/v1/market/**").permitAll()
                        // Notification owns validation of the short-lived, single-use ticket.
                        .pathMatchers("/api/v1/notifications/ws").permitAll()
                        .pathMatchers("/api/v1/admin/kyc/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ROLE_REVIEWER", "SCOPE_ADMIN", "SCOPE_REVIEWER")
                        .pathMatchers("/api/v1/**").authenticated()
                        .anyExchange().denyAll());

        if (jwtProperties.enabled()) {
            http.oauth2ResourceServer(oauth2 -> oauth2
                    .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        }
        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "security.jwt.enabled", havingValue = "true")
    ReactiveJwtDecoder reactiveJwtDecoder(JwtProperties properties) {
        if (!StringUtils.hasText(properties.issuerUri()) && !StringUtils.hasText(properties.jwkSetUri())) {
            throw new IllegalStateException(
                    "JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI");
        }

        NimbusReactiveJwtDecoder decoder = StringUtils.hasText(properties.jwkSetUri())
                ? NimbusReactiveJwtDecoder.withJwkSetUri(properties.jwkSetUri()).build()
                : NimbusReactiveJwtDecoder.withIssuerLocation(properties.issuerUri()).build();

        OAuth2TokenValidator<Jwt> issuerValidator = StringUtils.hasText(properties.issuerUri())
                ? JwtValidators.createDefaultWithIssuer(properties.issuerUri())
                : JwtValidators.createDefault();
        OAuth2TokenValidator<Jwt> audienceValidator = audienceValidator(properties.audience());
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuerValidator, audienceValidator));
        return decoder;
    }

    private Converter<Jwt, Flux<GrantedAuthority>> jwtGrantedAuthoritiesConverter() {
        return jwt -> Flux.fromIterable(authorities(jwt));
    }

    private ReactiveJwtAuthenticationConverter jwtAuthenticationConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter());
        return converter;
    }

    private Collection<GrantedAuthority> authorities(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        addClaimAuthorities(authorities, jwt.getClaimAsStringList("scope"), "SCOPE_");
        addClaimAuthorities(authorities, jwt.getClaimAsStringList("scp"), "SCOPE_");
        addClaimAuthorities(authorities, jwt.getClaimAsStringList("roles"), "ROLE_");
        String role = jwt.getClaimAsString("role");
        if (StringUtils.hasText(role)) {
            addAuthority(authorities, role, "ROLE_");
        }
        return authorities;
    }

    private void addClaimAuthorities(List<GrantedAuthority> authorities, List<String> values, String prefix) {
        if (values != null) {
            values.forEach(value -> addAuthority(authorities, value, prefix));
        }
    }

    private void addAuthority(List<GrantedAuthority> authorities, String value, String prefix) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        String normalized = value.startsWith(prefix) || value.startsWith("ROLE_") || value.startsWith("SCOPE_")
                ? value
                : prefix + value;
        if (authorities.stream().noneMatch(authority -> authority.getAuthority().equals(normalized))) {
            authorities.add(new SimpleGrantedAuthority(normalized));
        }
    }

    private OAuth2TokenValidator<Jwt> audienceValidator(String audience) {
        if (!StringUtils.hasText(audience)) {
            return token -> OAuth2TokenValidatorResult.success();
        }
        OAuth2Error error = new OAuth2Error("invalid_token", "The token audience is not trusted.", null);
        return token -> token.getAudience().contains(audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(error);
    }
}
