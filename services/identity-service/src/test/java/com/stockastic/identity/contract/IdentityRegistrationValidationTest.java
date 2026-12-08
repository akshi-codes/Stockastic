package com.stockastic.identity.contract;

import static org.assertj.core.api.Assertions.assertThat;

import com.stockastic.identity.config.ConsentPolicyProperties;
import com.stockastic.identity.service.IdentityRegistrationService;
import org.junit.jupiter.api.Test;

class IdentityRegistrationValidationTest {
    @Test
    void comparisonNormalizationIsStableAndConsentPolicyIsExternalized() {
        assertThat(IdentityRegistrationService.normalizeEmail(" Investor@Example.COM "))
                .isEqualTo("investor@example.com");
        assertThat(IdentityRegistrationService.normalizeMobile(" +919876543210 "))
                .isEqualTo("+919876543210");
        ConsentPolicyProperties policy = new ConsentPolicyProperties("2026-08", "2026-08");
        assertThat(policy.currentVersion("TERMS_OF_SERVICE")).isEqualTo("2026-08");
        assertThat(policy.currentVersion("PRIVACY_NOTICE")).isEqualTo("2026-08");
    }
}
