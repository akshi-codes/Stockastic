package com.stockastic.identity.controller;

import java.util.UUID;

import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.dto.response.CurrentUserResponse;
import com.stockastic.identity.exception.CurrentUserUnauthorizedException;
import com.stockastic.identity.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("database")
@RequiredArgsConstructor
public class CurrentUserController {
    private final CurrentUserService currentUserService;

    @GetMapping("/api/v1/identity/me")
    public ResponseEntity<CurrentUserResponse> currentUser(
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest request) {
        UUID subject;
        try {
            subject = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new CurrentUserUnauthorizedException();
        }
        String correlationId = String.valueOf(request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE));
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(currentUserService.getCurrentUser(subject, correlationId));
    }
}
