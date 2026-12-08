package com.stockastic.portfolio.service.impl;

import com.stockastic.portfolio.dto.request.PortfolioScaffoldRequest;
import com.stockastic.portfolio.dto.response.PortfolioScaffoldResponse;
import com.stockastic.portfolio.config.ServiceProperties;
import com.stockastic.portfolio.entity.PortfolioScaffoldEntity;
import com.stockastic.portfolio.exception.PortfolioScaffoldNotFoundException;
import com.stockastic.portfolio.mapper.PortfolioScaffoldMapper;
import com.stockastic.portfolio.repository.PortfolioScaffoldRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioScaffoldServiceImplTest {

    @Mock
    private PortfolioScaffoldRepository repository;

    @Test
    void createsAndMapsScaffoldRecord() {
        PortfolioScaffoldMapper mapper = new PortfolioScaffoldMapper(serviceProperties());
        PortfolioScaffoldServiceImpl service = new PortfolioScaffoldServiceImpl(repository, mapper);
        PortfolioScaffoldEntity saved = PortfolioScaffoldEntity.builder()
                .id(UUID.randomUUID())
                .reference("example")
                .createdAtUtc(Instant.now())
                .build();
        when(repository.save(any(PortfolioScaffoldEntity.class))).thenReturn(saved);

        PortfolioScaffoldResponse response = service.create(new PortfolioScaffoldRequest("example"));

        assertThat(response.serviceName()).isEqualTo("portfolio-service");
        assertThat(response.reference()).isEqualTo("example");
        assertThat(response.status()).isEqualTo("SCAFFOLD_ONLY");
    }

    @Test
    void raisesSpecificExceptionWhenRecordIsMissing() {
        UUID id = UUID.randomUUID();
        PortfolioScaffoldMapper mapper = new PortfolioScaffoldMapper(serviceProperties());
        PortfolioScaffoldServiceImpl service = new PortfolioScaffoldServiceImpl(repository, mapper);
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(PortfolioScaffoldNotFoundException.class);
    }
    private ServiceProperties serviceProperties() {
        return new ServiceProperties("portfolio-service", "Portfolio Service", 8084,
                "portfolio", "Portfolio scaffold");
    }
}
