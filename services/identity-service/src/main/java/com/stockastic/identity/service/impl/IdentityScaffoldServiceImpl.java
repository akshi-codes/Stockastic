package com.stockastic.identity.service.impl;

import com.stockastic.identity.dto.request.IdentityScaffoldRequest;
import com.stockastic.identity.dto.response.IdentityScaffoldResponse;
import com.stockastic.identity.exception.ScaffoldOnlyException;
import com.stockastic.identity.mapper.IdentityScaffoldMapper;
import com.stockastic.identity.repository.IdentityScaffoldRepository;
import com.stockastic.identity.service.IdentityScaffoldService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IdentityScaffoldServiceImpl implements IdentityScaffoldService {

    private final ObjectProvider<IdentityScaffoldRepository> repositoryProvider;
    private final IdentityScaffoldMapper mapper;

    @Override
    @Transactional
    public IdentityScaffoldResponse create(IdentityScaffoldRequest request) {
        // Registration and persistence are intentionally deferred to an approved domain story.
        throw new ScaffoldOnlyException(
                "Identity business behavior is not implemented in this scaffold.");
    }
}
