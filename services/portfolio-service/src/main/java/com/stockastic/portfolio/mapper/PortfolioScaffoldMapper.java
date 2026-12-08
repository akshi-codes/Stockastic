package com.stockastic.portfolio.mapper;

import com.stockastic.portfolio.dto.request.PortfolioScaffoldRequest;
import com.stockastic.portfolio.dto.response.PortfolioScaffoldResponse;
import com.stockastic.portfolio.entity.PortfolioScaffoldEntity;
import com.stockastic.portfolio.config.ServiceProperties;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class PortfolioScaffoldMapper {

    private final String serviceName;

    public PortfolioScaffoldMapper(ServiceProperties serviceProperties) {
        this.serviceName = serviceProperties.name();
    }

    public PortfolioScaffoldEntity toEntity(PortfolioScaffoldRequest request) {
        return PortfolioScaffoldEntity.builder()
                .id(UUID.randomUUID())
                .reference(request.reference())
                .createdAtUtc(Instant.now())
                .build();
    }

    public PortfolioScaffoldResponse toResponse(PortfolioScaffoldEntity entity) {
        return new PortfolioScaffoldResponse(
                entity.getId(),
                serviceName,
                entity.getReference(),
                "SCAFFOLD_ONLY",
                entity.getCreatedAtUtc());
    }
}
