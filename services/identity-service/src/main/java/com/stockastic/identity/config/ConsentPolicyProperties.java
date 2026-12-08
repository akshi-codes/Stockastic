package com.stockastic.identity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "identity.consent-policy")
public record ConsentPolicyProperties(String termsOfServiceVersion, String privacyNoticeVersion) {

    public String currentVersion(String consentType) {
        return switch (consentType) {
            case "TERMS_OF_SERVICE" -> termsOfServiceVersion;
            case "PRIVACY_NOTICE" -> privacyNoticeVersion;
            default -> null;
        };
    }
}
