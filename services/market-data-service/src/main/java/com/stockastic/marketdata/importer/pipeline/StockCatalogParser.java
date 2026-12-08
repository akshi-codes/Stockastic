package com.stockastic.marketdata.importer.pipeline;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.importer.exception.DependencyFailureClassification;
import com.stockastic.marketdata.importer.exception.ImportDependencyException;
import com.stockastic.marketdata.importer.exception.MalformedCatalogException;
import com.stockastic.marketdata.importer.constants.StockImportMessages;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.CatalogRow;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * 
 *          Parses stock catalog sources into CatalogDocument objects.
 *          This includes validating the structure of the catalog and computing
 *          a fingerprint for its content.
 *          The parser expects the catalog to have a "stocks" array and a
 *          "catalogVersion" field.
 *          The "stocks" array should contain objects representing individual
 *          stock entries.
 *          The "catalogVersion" field should be a string representing the
 *          version of the catalog.
 *          The parser will throw a MalformedCatalogException if the catalog
 *          does not meet these expectations.
 */
@Component
public class StockCatalogParser {
    private final ObjectMapper objectMapper;
    private final ResourceLoader resourceLoader;

    public StockCatalogParser(ObjectMapper objectMapper, ResourceLoader resourceLoader) {
        this.objectMapper = objectMapper;
        this.resourceLoader = resourceLoader;
    }

    /**
     * Parses the given source into a CatalogDocument.
     *
     * @param source the source to parse
     * @return the parsed CatalogDocument
     * @throws ImportDependencyException if the source cannot be read
     * @throws MalformedCatalogException if the catalog is malformed
     */
    public CatalogDocument parseCatalogSource(String source) {
        if (source == null || source.isBlank()) {
            throw new ImportDependencyException(DependencyFailureClassification.SOURCE,
                    com.stockastic.marketdata.importer.result.SafeReasonCode.SOURCE_UNREADABLE, true,
                    StockImportMessages.CATALOG_SOURCE_UNREADABLE);
        }
        Resource resource = resourceLoader.getResource(source);
        try (InputStream catalogInputStream = resource.getInputStream()) {
            byte[] catalogBytes = catalogInputStream.readAllBytes();
            if (catalogBytes.length == 0)
                throw new MalformedCatalogException(StockImportMessages.CATALOG_SOURCE_EMPTY);
            JsonNode root;
            try {
                root = objectMapper.readTree(catalogBytes);
            } catch (JsonProcessingException ex) {
                throw new MalformedCatalogException(StockImportMessages.CATALOG_DOCUMENT_INVALID);
            }
            if (root == null || !root.isObject())
                throw new MalformedCatalogException(StockImportMessages.CATALOG_DOCUMENT_NOT_OBJECT);
            JsonNode stockEntriesNode = root.get("stocks");
            if (stockEntriesNode == null || !stockEntriesNode.isArray())
                throw new MalformedCatalogException(StockImportMessages.CATALOG_STOCKS_NOT_ARRAY);
            List<CatalogRow> catalogEntries = new ArrayList<>();
            for (JsonNode stockEntryNode : stockEntriesNode) {
                if (!stockEntryNode.isObject())
                    throw new MalformedCatalogException(StockImportMessages.CATALOG_NON_OBJECT_ROW);
                catalogEntries.add(new CatalogRow(readTextField(stockEntryNode, "provider"),
                        readTextField(stockEntryNode, "providerInstrumentCode"),
                        readTextField(stockEntryNode, "symbol"), readTextField(stockEntryNode, "name"),
                        readTextField(stockEntryNode, "exchange"), readTextField(stockEntryNode, "market"),
                        readTextField(stockEntryNode, "sector"), readTextField(stockEntryNode, "currency"),
                        readTextField(stockEntryNode, "instrumentType"),
                        readTextField(stockEntryNode, "status")));
            }
            String catalogVersion = readTextField(root, "catalogVersion");
            return new CatalogDocument(catalogVersion, calculateCatalogFingerprint(catalogBytes), catalogEntries);
        } catch (MalformedCatalogException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new ImportDependencyException(DependencyFailureClassification.SOURCE,
                    com.stockastic.marketdata.importer.result.SafeReasonCode.SOURCE_UNREADABLE, true,
                    StockImportMessages.CATALOG_SOURCE_UNREADABLE);
        } catch (RuntimeException ex) {
            throw new MalformedCatalogException(StockImportMessages.CATALOG_DOCUMENT_INVALID);
        }
    }

    /**
     * Parses the given resource into a CatalogDocument.
     * This is used when the catalog source is provided as a Spring Resource rather
     * than a URL string.
     * 
     * @param resource the Spring Resource representing the catalog source
     * @return the parsed CatalogDocument
     */
    public CatalogDocument parseCatalogSource(Resource resource) {
        try {
            return parseCatalogSource(resource.getURL().toString());
        } catch (IOException ex) {
            throw new ImportDependencyException(DependencyFailureClassification.SOURCE,
                    com.stockastic.marketdata.importer.result.SafeReasonCode.SOURCE_UNREADABLE, true,
                    StockImportMessages.CATALOG_SOURCE_UNREADABLE);
        }
    }

    /**
     * Retrieves the text value of the specified field from the given JSON node.
     * Returns null if the field is missing or its value is null.
     * 
     * @param jsonObject the JSON object containing the field
     * @param fieldName  the name of the field to retrieve
     * @return the text value of the field, or null if the field is missing or its
     *         value is null
     */
    private static String readTextField(JsonNode jsonObject, String fieldName) {
        JsonNode fieldValueNode = jsonObject.get(fieldName);
        return fieldValueNode == null || fieldValueNode.isNull() ? null : fieldValueNode.asText();
    }

    /**
     * Computes the SHA-256 fingerprint of the given byte array.
     * It helps uniquely identify the catalog content.
     * 
     * @param catalogBytes the byte array to compute the fingerprint for
     * @return the hexadecimal representation of the SHA-256 fingerprint
     */
    private static String calculateCatalogFingerprint(byte[] catalogBytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(catalogBytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(StockImportMessages.HASH_ALGORITHM_UNAVAILABLE, ex);
        }
    }
}
