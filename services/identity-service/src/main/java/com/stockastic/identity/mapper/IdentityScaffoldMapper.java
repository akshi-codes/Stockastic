package com.stockastic.identity.mapper;

import com.stockastic.identity.dto.response.IdentityScaffoldResponse;
import com.stockastic.identity.entity.IdentityScaffoldEntity;
import org.springframework.stereotype.Component;

@Component
public class IdentityScaffoldMapper {

    public IdentityScaffoldResponse toResponse(IdentityScaffoldEntity entity) {
        return new IdentityScaffoldResponse(entity.getId(), entity.getDisplayName(), "SCAFFOLD_ONLY");
    }
}
