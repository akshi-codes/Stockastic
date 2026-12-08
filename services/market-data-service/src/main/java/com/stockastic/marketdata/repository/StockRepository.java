package com.stockastic.marketdata.repository;

import com.stockastic.marketdata.entity.StockMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

public interface StockRepository extends JpaRepository<StockMaster, UUID>, JpaSpecificationExecutor<StockMaster> {
    Optional<StockMaster> findByProviderInstrumentCode(String providerInstrumentCode);

    Optional<StockMaster> findByProviderInstrumentCodeAndExchangeAndSymbol(
            String providerInstrumentCode, String exchange, String symbol);

    Optional<StockMaster> findByProviderInstrumentCodeAndStatusAndExchangeIn(
            String providerInstrumentCode, String status, Collection<String> exchanges);

    java.util.List<StockMaster> findBySectorIgnoreCase(String sector);

}
