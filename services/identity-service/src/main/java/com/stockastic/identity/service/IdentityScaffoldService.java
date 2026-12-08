package com.stockastic.identity.service;

import com.stockastic.identity.dto.request.IdentityScaffoldRequest;
import com.stockastic.identity.dto.response.IdentityScaffoldResponse;

public interface IdentityScaffoldService {

    IdentityScaffoldResponse create(IdentityScaffoldRequest request);
}
