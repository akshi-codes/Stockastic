package com.stockastic.marketdata.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;

@Getter @Setter
@Validated
@Profile("database")
@ConfigurationProperties(prefix = "stockastic.database")
public class DatabaseProperties {
    @NotBlank private String url;
    @NotBlank private String username;
    @NotBlank private String password;
    @NotBlank private String schema = "market_data";
}
