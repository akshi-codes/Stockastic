package com.stockastic.marketdata.service.impl;

import com.stockastic.marketdata.dto.response.MarketValuationResponseV1;
import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.exception.PersistenceNotConfiguredException;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.service.MarketValuationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Market Data owns valuation reads. The scaffold has no approved current-price
 * persistence model yet, so known instruments are returned as unavailable rather
 * than being assigned a fabricated price.
 */
@Service
@RequiredArgsConstructor
public class MarketValuationServiceImpl implements MarketValuationService {
    private final ObjectProvider<StockRepository> stockRepositoryProvider;

    @Override
    @Transactional(readOnly = true)
    public MarketValuationResponseV1 value(List<UUID> stockIds) {
        StockRepository repository = stockRepositoryProvider.getIfAvailable();
        if (repository == null) {
            throw new PersistenceNotConfiguredException();
        }

        Map<UUID, StockMaster> stocks = new HashMap<>();
        repository.findAllById(stockIds).forEach(stock -> stocks.put(stock.getId(), stock));
        OffsetDateTime valuationTime = OffsetDateTime.now();
        List<MarketValuationResponseV1.Valuation> valuations = stockIds.stream()
                .map(stockId -> toValuation(stockId, stocks.get(stockId), valuationTime))
                .toList();
        return new MarketValuationResponseV1(valuations);
    }

    private MarketValuationResponseV1.Valuation toValuation(
            UUID stockId, StockMaster stock, OffsetDateTime valuationTime) {
        if (stock == null) {
            return new MarketValuationResponseV1.Valuation(
                    stockId, null, null, valuationTime,
                    MarketValuationResponseV1.Freshness.UNAVAILABLE, "STOCK_NOT_FOUND");
        }
        return new MarketValuationResponseV1.Valuation(
                stockId, stock.getCurrency(), null, valuationTime,
                MarketValuationResponseV1.Freshness.UNAVAILABLE, "PRICE_UNAVAILABLE");
    }
}
