package com.stockastic.marketdata.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI marketDataOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Market Data Service API")
                .version("v1")
                .description("Gateway-routed market data contract scaffold."));
    }
}
