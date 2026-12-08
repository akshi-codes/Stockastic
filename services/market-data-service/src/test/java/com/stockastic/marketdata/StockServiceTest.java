package com.stockastic.marketdata;

import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.mapper.StockMapper;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.service.impl.StockServiceImpl;
import com.stockastic.marketdata.dto.request.StockDiscoveryRequest;
import com.stockastic.marketdata.exception.InternalContractException;
import com.stockastic.marketdata.audit.AuditEventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class StockServiceTest {
    @Test
    void getsAndMapsStockThroughRepository() {
        StockRepository repository = mock(StockRepository.class);
        StockMapper mapper = new StockMapper();
        UUID id = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now();
        StockMaster entity = new StockMaster(id, "YAHOO:NSE:AAPL.NS", "AAPL", "Apple Inc.",
                "NSE", "INDIA", "Technology", "INR", "EQUITY", "ACTIVE", now, now);
        when(repository.findById(id)).thenReturn(java.util.Optional.of(entity));

        ObjectProvider<StockRepository> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(repository);
        var audit = mock(AuditEventService.class);
        var result = new StockServiceImpl(provider, mapper, audit)
                .getById(id);

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.symbol()).isEqualTo("AAPL");
        assertThat(result.name()).isEqualTo("Apple Inc.");
        assertThat(result.exchange()).isEqualTo("NSE");
        assertThat(result.market()).isEqualTo("INDIA");
        assertThat(result.sector()).isEqualTo("Technology");
        assertThat(result.currency()).isEqualTo("INR");
        assertThat(result.instrumentType()).isEqualTo("EQUITY");
        assertThat(result.status()).isEqualTo("ACTIVE");
        verify(repository).findById(id);
        verifyNoInteractions(audit);
    }

    @Test
    void rejectsUnsupportedDiscoveryFilterWithFieldErrorMetadata() {
        StockRepository repository = mock(StockRepository.class);
        ObjectProvider<StockRepository> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(repository);
        StockServiceImpl service = new StockServiceImpl(provider, new StockMapper(), mock(AuditEventService.class));

        assertThatThrownBy(() -> service.discover(new StockDiscoveryRequest(" rel ", "NYSE", null, null, null, 1, 20)))
                .isInstanceOfSatisfying(InternalContractException.class, error -> {
                    assertThat(error.field()).isEqualTo("exchange");
                    assertThat(error.code()).isEqualTo("INVALID_EXCHANGE");
                });
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsPageSizeAboveConfiguredMaximum() {
        StockRepository repository = mock(StockRepository.class);
        ObjectProvider<StockRepository> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(repository);
        StockServiceImpl service = new StockServiceImpl(provider, new StockMapper(), mock(AuditEventService.class));

        assertThatThrownBy(() -> service.discover(new StockDiscoveryRequest(null, null, null, null, "name:desc", 1, 101)))
                .isInstanceOfSatisfying(InternalContractException.class, error -> assertThat(error.field()).isEqualTo("pageSize"));
        verifyNoInteractions(repository);
    }
}
