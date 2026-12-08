package com.stockastic.identity.dto.response;

public record RegistrationPolicyResponse(
        String termsOfServiceVersion,
        String privacyNoticeVersion) {
}
