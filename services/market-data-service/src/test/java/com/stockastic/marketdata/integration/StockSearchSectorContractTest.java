package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.controller.StockController;
import com.stockastic.marketdata.repository.StockRepository;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Method;
import static org.assertj.core.api.Assertions.assertThat;

class StockSearchSectorContractTest {
    @Test void repositorySupportsNormalizedSectorAndControllerHasNoImportAdminRoutes() {
        assertThat(StockRepository.class.getDeclaredMethods()).anyMatch(method -> method.getName().equals("findBySectorIgnoreCase"));
        for (Method method : StockController.class.getDeclaredMethods()) {
            assertThat(method.getName().toLowerCase()).doesNotContain("import", "admin");
        }
    }
}
