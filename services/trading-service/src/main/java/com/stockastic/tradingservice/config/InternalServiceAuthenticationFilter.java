package com.stockastic.tradingservice.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/** Authenticates only signed service tokens on internal routes. */
public final class InternalServiceAuthenticationFilter extends OncePerRequestFilter {

    public static final String SERVICE_IDENTITY_AUTHORITY = "SERVICE_IDENTITY";
    public static final String SERVICE_TOKEN_TYPE = "service";
    public static final String INTERNAL_SCOPE = "internal";

    private final InternalServiceAuthenticationProperties properties;
    private final JwtDecoder decoder;

    public InternalServiceAuthenticationFilter(
            InternalServiceAuthenticationProperties properties,
            JwtDecoder decoder) {
        this.properties = properties;
        this.decoder = decoder;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !properties.enabled()
                || !path.startsWith(request.getContextPath() + "/internal/v1/")
                || path.equals(request.getContextPath() + "/internal/v1/identity/token");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String token = request.getHeader(properties.headerName());
        Jwt jwt = decode(decoder, token);
        if (jwt != null) {
            String serviceName = jwt.getClaimAsString("service_name");
            if (SERVICE_TOKEN_TYPE.equals(jwt.getClaimAsString("token_type"))
                    && INTERNAL_SCOPE.equals(jwt.getClaimAsString("scope"))
                    && serviceName != null
                    && serviceName.equals(jwt.getSubject())
                    && properties.isCallerAllowed(serviceName)) {
                SecurityContextHolder.getContext().setAuthentication(serviceAuthentication(jwt, serviceName));
            } else {
                SecurityContextHolder.clearContext();
            }
        } else if (StringUtils.hasText(token)) {
            SecurityContextHolder.clearContext();
        }
        filterChain.doFilter(request, response);
    }

    private Jwt decode(JwtDecoder decoder, String token) {
        if (decoder == null || !StringUtils.hasText(token)) {
            return null;
        }
        try {
            return decoder.decode(token);
        } catch (JwtException | IllegalArgumentException ignored) {
            return null;
        }
    }

    private UsernamePasswordAuthenticationToken serviceAuthentication(Jwt jwt, String serviceName) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(SERVICE_IDENTITY_AUTHORITY));
        authorities.add(new SimpleGrantedAuthority("SERVICE_CALLER_" + serviceName.toUpperCase().replace('-', '_')));
        Object permissions = jwt.getClaim("permissions");
        if (permissions instanceof List<?> values) {
            for (Object value : values) {
                if (value instanceof String permission && StringUtils.hasText(permission)) {
                    authorities.add(new SimpleGrantedAuthority(permission));
                    authorities.add(new SimpleGrantedAuthority("SCOPE_" + permission));
                }
            }
        }
        String principal = StringUtils.hasText(jwt.getSubject()) ? jwt.getSubject() : serviceName;
        return new UsernamePasswordAuthenticationToken(principal, jwt.getTokenValue(), authorities);
    }
}
