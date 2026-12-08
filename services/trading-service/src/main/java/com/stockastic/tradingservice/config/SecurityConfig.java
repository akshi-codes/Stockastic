package com.stockastic.tradingservice.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.Nullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityProperties properties,
            TradingSecurityErrorHandler errorHandler,
            InternalServiceAuthenticationProperties internalProperties,
            @Nullable @Qualifier("internalJwtDecoder") JwtDecoder internalJwtDecoder,
            @Nullable @Qualifier("jwtDecoder") JwtDecoder userJwtDecoder) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/actuator/health/**",
                                "/internal/v1/trading/health",
                                "/internal/openapi/**",
                                "/internal/swagger-ui/**")
                        .permitAll()
                        .requestMatchers("/internal/v1/**")
                        .hasAuthority(InternalServiceAuthenticationFilter.SERVICE_IDENTITY_AUTHORITY)
                        // Trading operations are investor-owned. An admin claim alone must not
                        // grant access to investor orders or other user-owned trading resources.
                        .requestMatchers("/api/v1/trading/**")
                        .hasAnyAuthority("ROLE_USER", "ROLE_INVESTOR", "SCOPE_USER", "SCOPE_INVESTOR")
                        .requestMatchers("/api/v1/**").authenticated()
                        .anyRequest().denyAll());

        if (properties.jwt() != null && properties.jwt().enabled()) {
            http.oauth2ResourceServer(oauth2 -> oauth2
                    .authenticationEntryPoint(errorHandler)
                    .jwt(jwt -> jwt.decoder(requiredDecoder(userJwtDecoder))
                            .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        }

        http.addFilterBefore(
                new GatewayOnlyFilter(properties, errorHandler),
                BearerTokenAuthenticationFilter.class);
        http.addFilterAfter(
                new InternalServiceAuthenticationFilter(internalProperties, internalJwtDecoder),
                BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "stockastic.security.jwt.enabled", havingValue = "true")
    JwtDecoder jwtDecoder(SecurityProperties properties) {
        SecurityProperties.Jwt jwt = properties.jwt();
        NimbusJwtDecoder decoder = StringUtils.hasText(jwt.jwkSetUri())
                ? NimbusJwtDecoder.withJwkSetUri(jwt.jwkSetUri()).build()
                : NimbusJwtDecoder.withIssuerLocation(jwt.issuerUri()).build();

        decoder.setJwtValidator(jwtValidator(jwt));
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

    static OAuth2TokenValidator<Jwt> jwtValidator(SecurityProperties.Jwt properties) {
        OAuth2TokenValidator<Jwt> issuer = StringUtils.hasText(properties.issuerUri())
                ? JwtValidators.createDefaultWithIssuer(properties.issuerUri())
                : JwtValidators.createDefault();
        OAuth2TokenValidator<Jwt> audience = token -> token.getAudience().contains(properties.audience())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "The token audience is not trusted.", null));
        return new DelegatingOAuth2TokenValidator<>(issuer, audience);
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::authorities);
        return converter;
    }

    static Collection<GrantedAuthority> authorities(Jwt jwt) {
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

    private static void addClaimAuthorities(List<GrantedAuthority> authorities, List<String> values, String prefix) {
        if (values != null) {
            values.forEach(value -> addAuthority(authorities, value, prefix));
        }
    }

    private static void addAuthority(List<GrantedAuthority> authorities, String value, String prefix) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        String normalized = (value.startsWith("ROLE_") || value.startsWith("SCOPE_")
                ? value
                : prefix + value).toUpperCase(Locale.ROOT);
        if (authorities.stream().noneMatch(authority -> authority.getAuthority().equals(normalized))) {
            authorities.add(new SimpleGrantedAuthority(normalized));
        }
    }
}
