package com.stockastic.identity.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.Nullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder(PasswordHashingProperties properties) {
        return new BCryptPasswordEncoder(properties.bcryptStrength());
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationProperties jwtProperties,
            IdentitySecurityErrorHandler errorHandler,
            InternalServiceAuthenticationProperties internalAuthenticationProperties,
            @Nullable @Qualifier("internalJwtDecoder") JwtDecoder internalJwtDecoder,
            @Nullable @Qualifier("jwtDecoder") JwtDecoder userJwtDecoder) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/.well-known/jwks.json", "/oauth2/jwks").permitAll()
                        .requestMatchers(
                                "/api/v1/identity/auth/register",
                                "/api/v1/identity/auth/registration-policy",
                                "/api/v1/identity/auth/registration-status",
                                "/api/v1/identity/auth/login",
                                "/api/v1/identity/auth/refresh").permitAll()
                        .requestMatchers("/internal/v1/identity/token").permitAll()
                        .requestMatchers("/internal/v1/**")
                        .hasAuthority(InternalServiceAuthenticationFilter.SERVICE_IDENTITY_AUTHORITY)
                        .requestMatchers("/api/v1/identity/me")
                        .hasAnyAuthority("ROLE_INVESTOR", "ROLE_ADMIN", "ROLE_REVIEWER")
                        .requestMatchers("/api/v1/admin/kyc/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ROLE_REVIEWER", "SCOPE_ADMIN", "SCOPE_REVIEWER")
                        .requestMatchers("/api/v1/identity/**")
                        .hasAuthority("USER_CONTEXT")
                        .requestMatchers("/api/v1/**").authenticated()
                        .anyRequest().denyAll());

        if (jwtProperties.enabled()) {
            http.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt ->
                    jwt.decoder(requiredDecoder(userJwtDecoder))
                            .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        }
        http.addFilterAfter(
                new InternalServiceAuthenticationFilter(internalAuthenticationProperties, internalJwtDecoder),
                org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "security.jwt.enabled", havingValue = "true")
    JwtDecoder jwtDecoder(JwtAuthenticationProperties jwtProperties) {
        NimbusJwtDecoder decoder = StringUtils.hasText(jwtProperties.jwkSetUri())
                ? NimbusJwtDecoder.withJwkSetUri(jwtProperties.jwkSetUri()).build()
                : NimbusJwtDecoder.withIssuerLocation(jwtProperties.issuerUri()).build();
        decoder.setJwtValidator(jwtValidator(jwtProperties));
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
        converter.setJwtGrantedAuthoritiesConverter(this::authorities);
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

        if (hasAuthority(authorities, "ROLE_USER") || hasAuthority(authorities, "ROLE_INVESTOR")) {
            authorities.add(new SimpleGrantedAuthority("USER_CONTEXT"));
        }
        return authorities;
    }

    private void addClaimAuthorities(
            List<GrantedAuthority> authorities,
            List<String> values,
            String prefix) {
        if (values != null) {
            values.forEach(value -> addAuthority(authorities, value, prefix));
        }
    }

    private void addAuthority(List<GrantedAuthority> authorities, String value, String prefix) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        String normalized = value.startsWith(prefix)
                || value.startsWith("ROLE_")
                || value.startsWith("SCOPE_")
                ? value
                : prefix + value;
        if (!hasAuthority(authorities, normalized)) {
            authorities.add(new SimpleGrantedAuthority(normalized));
        }
    }

    private boolean hasAuthority(List<GrantedAuthority> authorities, String value) {
        return authorities.stream().anyMatch(authority -> authority.getAuthority().equals(value));
    }

    private OAuth2TokenValidator<Jwt> jwtValidator(JwtAuthenticationProperties properties) {
        OAuth2TokenValidator<Jwt> issuer = StringUtils.hasText(properties.issuerUri())
                ? JwtValidators.createDefaultWithIssuer(properties.issuerUri())
                : token -> OAuth2TokenValidatorResult.success();
        OAuth2TokenValidator<Jwt> audience = token -> token.getAudience().contains(properties.audience())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "The token audience is not trusted.", null));
        return new DelegatingOAuth2TokenValidator<>(issuer, audience);
    }
}
