package com.stockastic.identity.dto.response;

import java.util.UUID;

public record RegistrationResponse(
        UUID userId,
        String role,
        String accountStatus,
        String kycStatus) {
}
