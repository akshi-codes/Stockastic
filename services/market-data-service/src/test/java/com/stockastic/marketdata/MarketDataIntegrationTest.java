package com.stockastic.marketdata;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class MarketDataIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Environment environment;

    @Test
    void flywayCreatesOwnedSchemaAndHistory() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM information_schema.schemata WHERE schema_name = ?)",
                Boolean.class, "market_data")).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM market_data.flyway_schema_history WHERE version = '1'",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void flywayIsRestrictedToTheOwnedSchema() {
        assertThat(environment.getProperty("spring.flyway.default-schema")).isEqualTo("market_data");
        assertThat(environment.getProperty("spring.flyway.schemas")).isEqualTo("market_data");
        assertThat(environment.getProperty("spring.flyway.locations"))
                .isEqualTo("classpath:db/migration");
        assertThat(environment.getProperty("spring.flyway.create-schemas")).isEqualTo("true");
    }

    @Test
    void hibernateDdlGenerationIsDisabled() {
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("none");
        assertThat(environment.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
        assertThat(environment.getProperty("spring.jpa.properties.hibernate.default_schema")).isEqualTo("market_data");
    }
}
