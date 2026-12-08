package com.stockastic.marketdata.mapper;

import org.springframework.stereotype.Component;

import com.stockastic.marketdata.dto.response.StockResponse;
import com.stockastic.marketdata.dto.response.StockDiscoveryResponse;
import com.stockastic.marketdata.entity.StockMaster;

@Component
public class StockMapper {

    public StockResponse toResponse(StockMaster entity) {
        return new StockResponse(entity.getId(),
                entity.getSymbol(),
                entity.getName(),
                entity.getExchange(),
                entity.getMarket(),
                entity.getSector(),
                entity.getCurrency(),
                entity.getInstrumentType(),
                entity.getStatus());
    }

    public StockDiscoveryResponse.Item toDiscoveryItem(StockMaster entity) {
        String listingCode = com.stockastic.marketdata.provider.ProviderListingCode
                .fromProviderInstrumentCode(entity.getProviderInstrumentCode()).publicCode();
        return new StockDiscoveryResponse.Item(entity.getId(), entity.getSymbol(), listingCode, entity.getName(), entity.getExchange(),
                entity.getMarket(), entity.getSector(), entity.getCurrency(), entity.getInstrumentType(), entity.getStatus());
    }
}
