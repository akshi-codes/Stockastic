package com.stockastic.tradingservice.security;

import com.stockastic.tradingservice.config.CorrelationIdFilter;
import com.stockastic.tradingservice.eligibility.AuthenticatedSubject;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Resolves authority only from the verified Spring Security JWT context. */
public final class VerifiedAuthenticatedSubjectResolver implements AuthenticatedSubjectResolver {

    @Override
    public AuthenticatedSubject resolve() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !authentication.isAuthenticated()) {
            throw new UnauthenticatedSubjectException();
        }

        Jwt jwt = jwtAuthentication.getToken();
        UUID userId = parseUserId(jwt.getSubject());
        String role = resolveRole(jwt, authentication.getAuthorities());
        String correlationId = resolveCorrelationId();
        if (userId == null || !StringUtils.hasText(role)) {
            throw new UnauthenticatedSubjectException();
        }
        return new AuthenticatedSubject(userId, role, correlationId);
    }

    private UUID parseUserId(String subject) {
        if (!StringUtils.hasText(subject)) {
            return null;
        }
        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private String resolveRole(Jwt jwt, Collection<? extends GrantedAuthority> authorities) {
        String role = jwt.getClaimAsString("role");
        if (!StringUtils.hasText(role)) {
            List<String> roles = jwt.getClaimAsStringList("roles");
            role = roles == null ? null : roles.stream().findFirst().orElse(null);
        }
        if (!StringUtils.hasText(role) && authorities != null) {
            role = authorities.stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(value -> value != null && value.startsWith("ROLE_"))
                    .map(value -> value.substring("ROLE_".length()))
                    .findFirst()
                    .orElse(null);
        }
        if (!StringUtils.hasText(role)) {
            return null;
        }
        return role.startsWith("ROLE_") ? role.substring("ROLE_".length()) : role;
    }

    private String resolveCorrelationId() {
        String value = MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID);
        return StringUtils.hasText(value) ? value : UUID.randomUUID().toString();
    }
}
