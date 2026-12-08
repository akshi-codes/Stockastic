package com.stockastic.identity.service;

import com.stockastic.identity.dto.response.LoginResponse;

public interface IdentitySessionService {
    RefreshResult refresh(String refreshToken, String correlationId);

    record RefreshResult(Status status, LoginResponse response, String refreshToken) {
        public enum Status { ROTATED, REJECTED }

        public static RefreshResult rotated(LoginResponse response, String refreshToken) {
            return new RefreshResult(Status.ROTATED, response, refreshToken);
        }

        public static RefreshResult rejected() {
            return new RefreshResult(Status.REJECTED, null, null);
        }
    }
}
