package com.stockastic.portfolio.controller;

import com.stockastic.portfolio.config.ServiceProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller that provides an endpoint to check the readiness status of the service.
 * ReadinessController
 */
@RestController
public class ReadinessController {

    private final String serviceName;

    public ReadinessController(ServiceProperties serviceProperties) {
        this.serviceName = serviceProperties.name();
    }


    /**
     * Checks the readiness status of the service.
     * @return a map containing the readiness status and service name
     */
    @GetMapping("/health/readiness")
    public Map<String, String> readiness() {
        return Map.of("status", "UP", "service", serviceName);
    }
}
