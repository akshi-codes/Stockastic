package com.stockastic.portfolio.controller;

import com.stockastic.portfolio.dto.request.PortfolioScaffoldRequest;
import com.stockastic.portfolio.dto.response.PortfolioScaffoldResponse;
import com.stockastic.portfolio.service.PortfolioScaffoldService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioScaffoldControllerTest {

    @Mock
    private PortfolioScaffoldService service;

    @InjectMocks
    private PortfolioScaffoldController controller;

    @Test
    void delegatesCreateToServiceAndReturnsResponseDto() {
        PortfolioScaffoldRequest request = new PortfolioScaffoldRequest("example");
        PortfolioScaffoldResponse expected = new PortfolioScaffoldResponse(
                UUID.randomUUID(), "portfolio-service", "example", "SCAFFOLD_ONLY", Instant.now());
        when(service.create(request)).thenReturn(expected);

        assertThat(controller.create(request)).isEqualTo(expected);
    }
}
