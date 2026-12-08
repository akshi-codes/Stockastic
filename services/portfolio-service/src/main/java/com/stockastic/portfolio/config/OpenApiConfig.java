package com.stockastic.portfolio.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI portfolioServiceOpenAPI(ServiceProperties serviceProperties) {
        String displayName = serviceProperties.displayName();
        String serviceName = serviceProperties.name();
        return new OpenAPI()
                .info(new Info()
                        .title(displayName + " API")
                        .version("v1")
                        .description(serviceName + " API. Public routes use /api/v1, explicit DTOs, "
                                + "decimal-safe values, UTC timestamps, X-Correlation-Id propagation, "
                                + "and the standard error envelope. Domain mutations require idempotency keys."));
    }
}
