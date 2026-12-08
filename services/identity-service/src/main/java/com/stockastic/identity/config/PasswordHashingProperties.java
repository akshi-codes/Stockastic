package com.stockastic.identity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "identity.security.password-hashing")
public record PasswordHashingProperties(int bcryptStrength) {
    public PasswordHashingProperties {
        if (bcryptStrength < 10 || bcryptStrength > 31) {
            throw new IllegalArgumentException("bcryptStrength must be between 10 and 31");
        }
    }
}
