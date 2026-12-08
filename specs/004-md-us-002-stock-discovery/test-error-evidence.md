# MD-US-002 Test Error Investigation

## Duplicate `stockCatalogParser`

The initial full Maven run failed during `LocalProfileIntegrationTest` with a duplicate Spring bean name for `stockCatalogParser`, reporting classes in `com.stockastic.marketdata.importer` and `com.stockastic.marketdata.importer.pipeline`.

Source inspection found only the pipeline implementation:

`services/market-data-service/src/main/java/com/stockastic/marketdata/importer/pipeline/StockCatalogParser.java`

The other class was stale compiled output under `target/classes`, not a current source file. A clean build removed generated output and eliminated the duplicate-parser error. The clean run then exposed and fixed a separate discovery-service constructor wiring issue by adding an explicit `@Autowired` four-argument constructor while preserving the three-argument unit-test constructor.

Verification:

```powershell
cd services/market-data-service
./mvnw.cmd -Dtest=LocalProfileIntegrationTest test
```

Result: 1 test passed, 0 failures, 0 errors.
