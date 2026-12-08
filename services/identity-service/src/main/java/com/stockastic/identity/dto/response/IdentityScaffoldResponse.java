package com.stockastic.identity.dto.response;

import java.util.UUID;

public record IdentityScaffoldResponse(
        UUID id,
        String displayName,
        String status) {
}
