package com.stockastic.identity.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
        @NotBlank
        @Email
        @Size(max = 320)
        String email,
        @NotBlank
        @Pattern(regexp = RegistrationRequest.INDIAN_MOBILE_PATTERN,
                message = "Mobile must be +91 followed by a 10-digit number starting with 6, 7, 8, or 9.")
        String mobile,
        @NotBlank
        @Size(min = 12, max = 128)
        @Pattern(regexp = RegistrationRequest.PASSWORD_COMPLEXITY_PATTERN,
                message = "Password must include an uppercase letter, a number, and a special character.")
        String password,
        @NotBlank
        @Size(min = 2, max = 120)
        @Pattern(regexp = "[\\p{L}][\\p{L} .'-]*", message = "Full name contains invalid characters.")
        String fullName,
        @NotEmpty
        @Size(max = 2)
        @Valid
        List<RegistrationConsentRequest> consents) {
    public static final String INDIAN_MOBILE_PATTERN = "\\+91[6-9]\\d{9}";
    public static final String PASSWORD_COMPLEXITY_PATTERN = "(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).*";
}
