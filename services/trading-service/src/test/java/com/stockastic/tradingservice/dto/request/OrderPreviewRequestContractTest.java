package com.stockastic.tradingservice.dto.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderPreviewRequestContractTest {

    private static final UUID STOCK_ID = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void bindsTheSameOrderIdentityNamesUsedByPlaceOrder() throws Exception {
        OrderPreviewRequest request = objectMapper.readValue("""
                {
                  "stockId": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
                  "orderSide": "BUY",
                  "orderType": "MARKET",
                  "quantity": 50,
                  "limitPrice": null
                }
                """, OrderPreviewRequest.class);

        assertThat(request.stockId()).isEqualTo(STOCK_ID);
        assertThat(request.orderSide()).isEqualTo("BUY");
        assertThat(request.quantity()).isEqualByComparingTo(new BigDecimal("50"));
    }

    @Test
    void rejectsTheOldSideNameAndServerOwnedFields() {
        assertThatThrownBy(() -> read("""
                {
                  "stockId": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
                  "side": "BUY",
                  "orderType": "MARKET",
                  "quantity": 50
                }
                """))
                .isInstanceOf(Exception.class);

        assertThatThrownBy(() -> read("""
                {
                  "stockId": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
                  "orderSide": "BUY",
                  "orderType": "MARKET",
                  "quantity": 50,
                  "reservationId": "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"
                }
                """))
                .isInstanceOf(Exception.class);
    }

    private OrderPreviewRequest read(String json) throws Exception {
        return objectMapper.readValue(json, OrderPreviewRequest.class);
    }
}
