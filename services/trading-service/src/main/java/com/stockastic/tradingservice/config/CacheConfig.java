package com.stockastic.tradingservice.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheConfig {
    @Bean
    CacheManager cacheManager(TradingCacheProperties properties) {
        CaffeineCacheManager manager = new CaffeineCacheManager(properties.readModelName());
        var builder = Caffeine.newBuilder()
                .maximumSize(properties.maximumSize())
                .expireAfterWrite(properties.ttl());
        if (properties.recordStats()) {
            builder.recordStats();
        }
        manager.setCaffeine(builder);
        return manager;
    }
}
