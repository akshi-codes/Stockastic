package com.stockastic.identity.service;

import java.util.UUID;

import com.stockastic.identity.dto.response.CurrentUserResponse;

public interface CurrentUserService {
    CurrentUserResponse getCurrentUser(UUID verifiedSubject, String correlationId);
}
