package com.stockastic.marketdata.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.Nullable;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, MarketDataProperties properties,
                                            ApiSecurityErrorHandler errorHandler,
                                            GatewayIdentityFilter gatewayIdentityFilter,
                                            InternalServiceAuthenticationProperties internalProperties,
                                            @Nullable @Qualifier("internalJwtDecoder") JwtDecoder internalJwtDecoder,
                                            @Nullable @Qualifier("jwtDecoder") JwtDecoder userJwtDecoder) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // .requestMatchers("/actuator/health/**", "/internal/health/readiness",
                        .requestMatchers("/actuator/health/**", "/actuator/metrics/**",
        "/internal/health/readiness",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/internal/v1/**")
                        .hasAuthority(InternalServiceAuthenticationFilter.SERVICE_IDENTITY_AUTHORITY)
                        // Keep the market route public at the authentication boundary for
                        // method negotiation. Spring MVC must receive unsupported methods
                        // so POST/PUT/etc. produce 405 Method Not Allowed instead of a
                        // misleading 401 from the catch-all authenticated rule.
                        .requestMatchers("/api/v1/market/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .addFilterBefore(gatewayIdentityFilter,
                        org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class);
        if (properties.getSecurity().getJwt().isEnabled()) {
            http.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt
                    .decoder(requiredDecoder(userJwtDecoder))
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        }
        http.addFilterAfter(
                new InternalServiceAuthenticationFilter(internalProperties, internalJwtDecoder),
                org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.security.jwt.enabled", havingValue = "true")
    JwtDecoder jwtDecoder(MarketDataProperties properties) {
        MarketDataProperties.Security.Jwt jwt = properties.getSecurity().getJwt();
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwt.getJwkSetUri()).build();
        OAuth2TokenValidator<Jwt> issuer = JwtValidators.createDefaultWithIssuer(jwt.getIssuerUri());
        OAuth2TokenValidator<Jwt> audience = token -> token.getAudience().contains(jwt.getAudience())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "The token audience is not trusted.", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuer, audience));
        return decoder;
    }

    private JwtDecoder requiredDecoder(JwtDecoder decoder) {
        if (decoder == null) {
            throw new IllegalStateException("JWT authentication is enabled but the user JWT decoder is unavailable");
        }
        return decoder;
    }

    @Bean(name = "internalJwtDecoder")
    @ConditionalOnProperty(name = "stockastic.security.internal.enabled", havingValue = "true")
    JwtDecoder internalJwtDecoder(InternalServiceAuthenticationProperties properties) {
        NimbusJwtDecoder decoder = StringUtils.hasText(properties.jwkSetUri())
                ? NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri()).build()
                : NimbusJwtDecoder.withIssuerLocation(properties.issuerUri()).build();
        OAuth2TokenValidator<Jwt> issuer = JwtValidators.createDefaultWithIssuer(properties.issuerUri());
        OAuth2TokenValidator<Jwt> audience = token -> token.getAudience().contains(properties.audience())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "The token audience is not trusted.", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuer, audience));
        return decoder;
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter((Converter<Jwt, Collection<GrantedAuthority>>) jwt -> authorities(jwt));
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
        if (values != null) values.forEach(value -> addAuthority(authorities, value, prefix));
    }

    private void addAuthority(List<GrantedAuthority> authorities, String value, String prefix) {
        if (!StringUtils.hasText(value)) return;
        String normalized = value.startsWith("ROLE_") || value.startsWith("SCOPE_") ? value : prefix + value;
        if (authorities.stream().noneMatch(authority -> authority.getAuthority().equals(normalized))) {
            authorities.add(new SimpleGrantedAuthority(normalized));
        }
    }
}
