package com.stockastic.identity.dto.response;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, AuthenticatedUserResponse user) { }
