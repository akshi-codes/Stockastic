package com.stockastic.marketdata.importer;

import com.stockastic.marketdata.importer.pipeline.StockCatalogParser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.importer.exception.ImportDependencyException;
import com.stockastic.marketdata.importer.exception.MalformedCatalogException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.ByteArrayResource;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockCatalogParserTest {
    private final StockCatalogParser parser = new StockCatalogParser(new ObjectMapper(), new DefaultResourceLoader());

    @Test void classifiesMalformedDocumentsWithoutExposingInput(@TempDir Path directory) throws Exception {
        Path source = directory.resolve("bad.json");
        Files.writeString(source, "{\"stocks\": [");
        assertThatThrownBy(() -> parser.parseCatalogSource(source.toUri().toString()))
                .isInstanceOf(MalformedCatalogException.class)
                .hasMessage("Catalog document is invalid");
    }

    @Test void classifiesUnreadableSourcesAsRetryable(@TempDir Path directory) {
        assertThatThrownBy(() -> parser.parseCatalogSource(directory.resolve("missing.json").toUri().toString()))
                .isInstanceOf(ImportDependencyException.class)
                .extracting("reasonCode").isEqualTo(com.stockastic.marketdata.importer.result.SafeReasonCode.SOURCE_UNREADABLE);
    }

    @Test void classifiesUnreadableResourcesAsRetryable() {
        var resource = new ByteArrayResource(new byte[0]) {
            @Override public java.net.URL getURL() throws java.io.IOException {
                throw new java.io.IOException("unreadable");
            }
        };
        assertThatThrownBy(() -> parser.parseCatalogSource(resource))
                .isInstanceOf(ImportDependencyException.class)
                .extracting("reasonCode").isEqualTo(com.stockastic.marketdata.importer.result.SafeReasonCode.SOURCE_UNREADABLE);
    }

    @Test void keepsBseLeadingZeroesAsStringsThroughParsing(@TempDir Path directory) throws Exception {
        Path source = directory.resolve("bse.json");
        Files.writeString(source, "{\"stocks\":[{\"provider\":\"yahoo\",\"providerInstrumentCode\":\"YAHOO:BSE:000123.BO\",\"symbol\":\"000123\",\"name\":\"Example\",\"exchange\":\"BSE\",\"market\":\"INDIA\",\"sector\":\"IT\",\"currency\":\"INR\",\"instrumentType\":\"EQUITY\",\"status\":\"ACTIVE\"}]}" );
        var row = parser.parseCatalogSource(source.toUri().toString()).stocks().getFirst();
        assertThat(row.symbol()).isEqualTo("000123");
        assertThat(row.providerInstrumentCode()).isEqualTo("YAHOO:BSE:000123.BO");
    }
}
