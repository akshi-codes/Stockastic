package com.stockastic.marketdata.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class ReadinessController {
    @GetMapping("/internal/health/readiness")
    public Map<String, String> readiness() {
        return Map.of("status", "UP", "service", "market-data-service");
    }
}
