package com.stockastic.identity.controller;

import com.stockastic.identity.dto.request.RegistrationRequest;
import com.stockastic.identity.dto.response.RegistrationResponse;
import com.stockastic.identity.dto.response.RegistrationPolicyResponse;
import com.stockastic.identity.dto.response.RegistrationStatusResponse;
import com.stockastic.identity.service.IdentityRegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("database")
@Validated
@RequestMapping("/api/v1/identity/auth")
@RequiredArgsConstructor
public class RegistrationController {
    private final IdentityRegistrationService registrationService;

    @Operation(summary = "Register an investor account", description = "Public Gateway-routed, rate-limited registration.")
    @ApiResponse(responseCode = "201", description = "Account created with a safe receipt")
    @ApiResponse(responseCode = "409", description = "Normalized email or mobile already exists")
    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody RegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.register(request));
    }

    @Operation(summary = "Read the current registration consent policy")
    @ApiResponse(responseCode = "200", description = "Current consent document versions")
    @GetMapping("/registration-policy")
    public RegistrationPolicyResponse registrationPolicy() {
        return registrationService.registrationPolicy();
    }

    @Operation(summary = "Resolve registration status for normalized identities")
    @ApiResponse(responseCode = "200", description = "Status-only registration outcome")
    @GetMapping("/registration-status")
    public RegistrationStatusResponse registrationStatus(
            @RequestParam @NotBlank @Email String email,
            @RequestParam @NotBlank @Pattern(regexp = "\\+[1-9]\\d{7,14}") String mobile) {
        return registrationService.registrationStatus(email, mobile);
    }
}
