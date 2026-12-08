package com.stockastic.marketdata.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * @author Aparna Baliga Mangalpady
 * @since 1.0
 * 
 * Entity representing a stock master record in the market data schema.
 * Contains details about the stock such as symbol, name, exchange, market, sector, currency, instrument type, and status.
 * Manages lifecycle timestamps for creation and updates.
 */
@Entity
@Table(name = "stock_master", schema = "market_data")
@Getter
public class StockMaster {
    @Id
    @Column(name = "stock_id", nullable = false, updatable = false)
    private UUID id;
    @Column(nullable = false, length = 32)
    private String symbol;
    @Column(nullable = false, length = 200)
    private String name;
    @Column(name = "provider_instrument_code", nullable = false, unique = true, length = 128)
    private String providerInstrumentCode;
    @Column(nullable = false, length = 16)
    private String exchange;
    @Column(nullable = false, length = 32)
    private String market;
    @Column(nullable = false, length = 100)
    private String sector;
    @Column(nullable = false, length = 8)
    private String currency;
    @Column(name = "instrument_type", nullable = false, length = 32)
    private String instrumentType;
    @Column(nullable = false, length = 16)
    private String status;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected StockMaster() {
        // Default constructor for JPA
    }

    public StockMaster(UUID id, String providerInstrumentCode, String symbol, String name,
                       String exchange, String market, String sector, String currency,
                       String instrumentType, String status, OffsetDateTime createdAt,
                       OffsetDateTime updatedAt) {
        this.id = id;
        this.providerInstrumentCode = providerInstrumentCode;
        this.symbol = symbol;
        this.name = name;
        this.exchange = exchange;
        this.market = market;
        this.sector = sector;
        this.currency = currency;
        this.instrumentType = instrumentType;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    @PrePersist
    void initializeLifecycleTimestamps() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = OffsetDateTime.now();
    }
}
