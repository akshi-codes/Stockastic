package com.stockastic.identity.dto.response;

import java.util.UUID;

public record CurrentUserResponse(
        UUID userId,
        String role,
        String accountStatus,
        String kycStatus,
        Boolean tradingEligible,
        Boolean reviewRequired) {
}
