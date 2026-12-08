package com.stockastic.identity.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistrationConsentRequest(
        @NotBlank
        @Pattern(regexp = "TERMS_OF_SERVICE|PRIVACY_NOTICE")
        String consentType,
        @NotBlank
        @Size(max = 64)
        String documentVersion) {
}
