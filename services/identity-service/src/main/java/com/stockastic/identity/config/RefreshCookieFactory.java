package com.stockastic.identity.config;

import java.time.Duration;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshCookieFactory {
    private final LoginSessionProperties properties;

    public String cookieName() {
        return properties.refreshCookieName();
    }

    public ResponseCookie replacement(String refreshToken) {
        return base(refreshToken).maxAge(properties.refreshTokenTtl()).build();
    }

    public ResponseCookie expired() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(properties.refreshCookieName(), value)
                .httpOnly(true)
                .secure(properties.secureCookie())
                .sameSite("Lax")
                .path(properties.refreshCookiePath());
    }
}
