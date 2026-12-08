package com.stockastic.identity.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.controller.RegistrationController;
import com.stockastic.identity.dto.response.RegistrationPolicyResponse;
import com.stockastic.identity.dto.response.RegistrationResponse;
import com.stockastic.identity.dto.response.RegistrationStatusResponse;
import com.stockastic.identity.exception.GlobalExceptionHandler;
import com.stockastic.identity.service.IdentityRegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class IdentityRegistrationContractTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        IdentityRegistrationService service = mock(IdentityRegistrationService.class);
        when(service.register(any())).thenReturn(new RegistrationResponse(
                UUID.fromString("11111111-1111-1111-1111-111111111111"), "INVESTOR", "ACTIVE", "NOT_SUBMITTED"));
        when(service.registrationPolicy()).thenReturn(new RegistrationPolicyResponse("2026-08", "2026-08"));
        when(service.registrationStatus("investor@example.com", "+919876543210"))
                .thenReturn(new RegistrationStatusResponse("NOT_REGISTERED"));
        ObjectMapper objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
        mockMvc = MockMvcBuilders.standaloneSetup(new RegistrationController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    @Test
    void returnsSafeCreatedReceipt() throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isCreated())
                .andExpect(header().exists(CorrelationIdFilter.HEADER_NAME))
                .andExpect(jsonPath("$.userId").value("11111111-1111-1111-1111-111111111111"))
                .andExpect(jsonPath("$.role").value("INVESTOR"))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.kycStatus").value("NOT_SUBMITTED"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void rejectsUnknownServerOwnedFields() throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest().replace("}", ",\"role\":\"ADMIN\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"+915876543210", "+91987654321", "+9198765432101", "9876543210", "+14155550100"})
    void rejectsMobileNumbersThatAreNotTenDigitIndianNumbers(String mobile) throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest().replace("+919876543210", mobile)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("mobile"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"validpassword!123", "ValidPassword!!!", "ValidPassword1234"})
    void rejectsPasswordsWithoutUppercaseNumberAndSpecialCharacter(String password) throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest().replace("ValidPassword!123", password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
    }

    @Test
    void exposesCurrentPolicyAndStatusOnlyRecoveryContract() throws Exception {
        mockMvc.perform(get("/api/v1/identity/auth/registration-policy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.termsOfServiceVersion").value("2026-08"))
                .andExpect(jsonPath("$.privacyNoticeVersion").value("2026-08"));

        mockMvc.perform(get("/api/v1/identity/auth/registration-status")
                        .param("email", "investor@example.com")
                        .param("mobile", "+919876543210"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("NOT_REGISTERED"))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    private String validRequest() {
        return "{\"email\":\"investor@example.com\",\"mobile\":\"+919876543210\","
                + "\"password\":\"ValidPassword!123\",\"fullName\":\"Asha Rao\","
                + "\"consents\":[{\"consentType\":\"TERMS_OF_SERVICE\",\"documentVersion\":\"2026-08\"},"
                + "{\"consentType\":\"PRIVACY_NOTICE\",\"documentVersion\":\"2026-08\"}]}";
    }
}
