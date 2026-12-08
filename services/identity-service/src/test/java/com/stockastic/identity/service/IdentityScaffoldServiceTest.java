package com.stockastic.identity.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.stockastic.identity.dto.request.IdentityScaffoldRequest;
import com.stockastic.identity.exception.ScaffoldOnlyException;
import com.stockastic.identity.mapper.IdentityScaffoldMapper;
import com.stockastic.identity.service.impl.IdentityScaffoldServiceImpl;
import org.junit.jupiter.api.Test;

class IdentityScaffoldServiceTest {

    private final IdentityScaffoldService service = new IdentityScaffoldServiceImpl(
            null,
            new IdentityScaffoldMapper());

    @Test
    void createRemainsExplicitlyUnimplementedInScaffold() {
        assertThatThrownBy(() -> service.create(new IdentityScaffoldRequest("Example")))
                .isInstanceOf(ScaffoldOnlyException.class)
                .hasMessageContaining("not implemented");
    }
}
