package com.stockastic.portfolio.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.Nullable;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.util.StringUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;


@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationProperties jwtProperties,
            SecurityErrorWriter errorWriter,
            GatewayAccessProperties gatewayAccessProperties,
            InternalServiceAuthenticationProperties internalProperties,
            @Nullable @Qualifier("internalJwtDecoder") JwtDecoder internalJwtDecoder,
            @Nullable @Qualifier("jwtDecoder") JwtDecoder userJwtDecoder) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setHeader("WWW-Authenticate", "Bearer");
                            errorWriter.write(response, request, 401, "UNAUTHORIZED",
                                    "Authentication is required.");
                        })
                        .accessDeniedHandler((request, response, exception) -> errorWriter.write(
                                response, request, 403, "FORBIDDEN",
                                "You are not authorized to access this resource.")))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health/**", "/health/readiness", "/v3/api-docs/**", "/swagger-ui/**")
                        .permitAll()
                        .requestMatchers("/internal/v1/**")
                        .hasAuthority(InternalServiceAuthenticationFilter.SERVICE_IDENTITY_AUTHORITY)
                        .anyRequest()
                        .access((authentication, context) -> jwtProperties.enabled()
                                ? new org.springframework.security.authorization.AuthorizationDecision(
                                        authentication.get().isAuthenticated())
                                : new org.springframework.security.authorization.AuthorizationDecision(true)));

        if (jwtProperties.enabled()) {
            http.oauth2ResourceServer(oauth2 -> oauth2
                    .authenticationEntryPoint((request, response, exception) -> errorWriter.write(
                            response, request, 401, "UNAUTHORIZED", "Authentication is required."))
                    .jwt(jwt -> jwt.decoder(requiredDecoder(userJwtDecoder))
                            .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        }

        http.addFilterAfter(new InternalServiceAuthenticationFilter(
                internalProperties, internalJwtDecoder),
                BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.security.jwt.enabled", havingValue = "true")
    JwtDecoder jwtDecoder(JwtAuthenticationProperties properties) {
        NimbusJwtDecoder decoder = StringUtils.hasText(properties.jwkSetUri())
                ? NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri()).build()
                : NimbusJwtDecoder.withIssuerLocation(properties.issuerUri()).build();
        OAuth2TokenValidator<Jwt> issuer = StringUtils.hasText(properties.issuerUri())
                ? JwtValidators.createDefaultWithIssuer(properties.issuerUri())
                : JwtValidators.createDefault();
        OAuth2TokenValidator<Jwt> audience = token -> token.getAudience().contains(properties.audience())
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
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();
            addAuthorities(authorities, jwt.getClaimAsStringList("roles"), "ROLE_");
            addAuthorities(authorities, jwt.getClaimAsStringList("scope"), "SCOPE_");
            addAuthorities(authorities, jwt.getClaimAsStringList("scp"), "SCOPE_");
            String role = jwt.getClaimAsString("role");
            if (StringUtils.hasText(role)) addAuthority(authorities, role, "ROLE_");
            return authorities;
        });
        return converter;
    }

    private void addAuthorities(Collection<GrantedAuthority> authorities, List<String> values, String prefix) {
        if (values != null) values.forEach(value -> addAuthority(authorities, value, prefix));
    }

    private void addAuthority(Collection<GrantedAuthority> authorities, String value, String prefix) {
        if (!StringUtils.hasText(value)) return;
        String normalized = value.startsWith("ROLE_") || value.startsWith("SCOPE_")
                ? value : prefix + value;
        authorities.add(new SimpleGrantedAuthority(normalized));
    }
}
