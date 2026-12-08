package com.stockastic.marketdata;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
class LocalProfileIntegrationTest {
    @Test
    void startsWithoutPostgresql() {
    }
}
