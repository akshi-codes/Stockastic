package com.stockastic.identity.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
@RequiredArgsConstructor
public class OpenApiConfig {

    private final ServiceProperties serviceProperties;

    @Bean
    OpenAPI identityServiceOpenAPI() {
        return new OpenAPI().info(new Info()
                .title(serviceProperties.displayName())
                .description(serviceProperties.responsibilities()
                        + " Registration is public only through the Gateway, rate limited, and returns a safe 201 receipt.")
                .version("0.1.0-SNAPSHOT"));
    }
}
