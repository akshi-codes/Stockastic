package com.stockastic.identity.service;

import com.stockastic.identity.dto.request.LoginRequest;
import com.stockastic.identity.dto.response.LoginResponse;

public interface IdentityAuthenticationService {
    AuthenticatedLogin authenticate(LoginRequest request, String trustedClientSource, String correlationId);
    record AuthenticatedLogin(LoginResponse response, String refreshToken) { }
}
