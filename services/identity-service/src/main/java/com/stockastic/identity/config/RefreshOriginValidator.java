package com.stockastic.identity.config;

import java.net.URI;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import com.stockastic.identity.exception.RefreshOriginDeniedException;
import com.stockastic.identity.service.SessionMetrics;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshOriginValidator {
    private final CorsProperties corsProperties;
    private final SessionMetrics metrics;

    public void validate(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        String candidate = origin == null || origin.isBlank() ? originOf(request.getHeader("Referer")) : origin;
        // The Gateway validates browser Origin and strips it before forwarding. When a browser
        // origin is present on a direct call, Identity independently enforces the same allow-list.
        if (candidate != null && !candidate.isBlank() && !allowedOrigins().contains(candidate)) {
            metrics.refresh("rejected", "origin_denied");
            throw new RefreshOriginDeniedException();
        }
    }

    private Set<String> allowedOrigins() {
        return Arrays.stream(corsProperties.allowedOrigins().split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    private String originOf(String referer) {
        if (referer == null || referer.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(referer);
            int port = uri.getPort();
            return uri.getScheme() + "://" + uri.getHost() + (port < 0 ? "" : ":" + port);
        } catch (IllegalArgumentException exception) {
            metrics.refresh("rejected", "origin_denied");
            throw new RefreshOriginDeniedException();
        }
    }
}
