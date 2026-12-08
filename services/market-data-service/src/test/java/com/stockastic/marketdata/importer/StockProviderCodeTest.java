package com.stockastic.marketdata.importer;

import com.stockastic.marketdata.importer.provider.StockProviderCode;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class StockProviderCodeTest {
    @Test
    void buildsYahooCodesForSupportedExchanges() {
        assertThat(StockProviderCode.yahoo("NSE", "ABC")).isEqualTo("YAHOO:NSE:ABC.NS");
        assertThat(StockProviderCode.yahoo("BSE", "000123")).isEqualTo("YAHOO:BSE:000123.BO");
    }
}
