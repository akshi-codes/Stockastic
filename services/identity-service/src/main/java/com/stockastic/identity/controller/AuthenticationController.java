package com.stockastic.identity.controller;

import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.config.RefreshCookieFactory;
import com.stockastic.identity.config.RefreshOriginValidator;
import com.stockastic.identity.dto.request.LoginRequest;
import com.stockastic.identity.dto.response.LoginResponse;
import com.stockastic.identity.exception.InvalidRefreshRequestException;
import com.stockastic.identity.exception.SessionInvalidException;
import com.stockastic.identity.service.IdentityAuthenticationService;
import com.stockastic.identity.service.IdentitySessionService;
import com.stockastic.identity.service.SessionMetrics;
import com.stockastic.identity.service.impl.IdentityAuthenticationServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

@RestController
@Profile("database")
public class AuthenticationController {
    private final IdentityAuthenticationService authenticationService;
    private final RefreshCookieFactory refreshCookieFactory;
    private final IdentitySessionService sessionService;
    private final RefreshOriginValidator refreshOriginValidator;
    private final SessionMetrics metrics;

    @Autowired
    public AuthenticationController(
            IdentityAuthenticationService authenticationService,
            RefreshCookieFactory refreshCookieFactory,
            IdentitySessionService sessionService,
            RefreshOriginValidator refreshOriginValidator,
            SessionMetrics metrics) {
        this.authenticationService = authenticationService;
        this.refreshCookieFactory = refreshCookieFactory;
        this.sessionService = sessionService;
        this.refreshOriginValidator = refreshOriginValidator;
        this.metrics = metrics;
    }

    public AuthenticationController(
            IdentityAuthenticationService authenticationService,
            RefreshCookieFactory refreshCookieFactory,
            IdentitySessionService sessionService,
            RefreshOriginValidator refreshOriginValidator) {
        this(authenticationService, refreshCookieFactory, sessionService, refreshOriginValidator, null);
    }

    public AuthenticationController(
            IdentityAuthenticationService authenticationService,
            RefreshCookieFactory refreshCookieFactory) {
        this(authenticationService, refreshCookieFactory, null, null, null);
    }

    @PostMapping("/api/v1/identity/auth/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        String correlationId = String.valueOf(servletRequest.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE));
        IdentityAuthenticationService.AuthenticatedLogin login = authenticationService.authenticate(request,
                servletRequest.getHeader(IdentityAuthenticationServiceImpl.TRUSTED_CLIENT_SOURCE_HEADER), correlationId);
        var cookie = refreshCookieFactory.replacement(login.refreshToken());
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(login.response());
    }

    @PostMapping("/api/v1/identity/auth/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @RequestBody(required = false) String body,
            HttpServletRequest request) {
        if (body != null && !body.isBlank()) {
            throw new InvalidRefreshRequestException("The refresh request must not include a body.");
        }
        refreshOriginValidator.validate(request);
        var cookie = WebUtils.getCookie(request, refreshCookieFactory.cookieName());
        if (cookie == null || cookie.getValue() == null || cookie.getValue().isBlank()) {
            if (metrics != null) metrics.refresh("rejected", "missing");
            throw new SessionInvalidException();
        }

        String correlationId = String.valueOf(request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE));
        IdentitySessionService.RefreshResult result = sessionService.refresh(cookie.getValue(), correlationId);
        if (result.status() == IdentitySessionService.RefreshResult.Status.REJECTED) {
            throw new SessionInvalidException();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.SET_COOKIE, refreshCookieFactory.replacement(result.refreshToken()).toString())
                .body(result.response());
    }
}
