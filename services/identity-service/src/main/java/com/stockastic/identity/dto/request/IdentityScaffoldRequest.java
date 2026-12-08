package com.stockastic.identity.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record IdentityScaffoldRequest(
        @NotBlank(message = "displayName is required")
        @Size(max = 120, message = "displayName must be 120 characters or fewer")
        String displayName) {
}
