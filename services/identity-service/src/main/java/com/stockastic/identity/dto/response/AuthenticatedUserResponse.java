package com.stockastic.identity.dto.response;

import java.util.UUID;

public record AuthenticatedUserResponse(UUID userId, String role, String status) { }
