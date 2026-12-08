package com.stockastic.identity.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.UUID;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.config.LoginSessionProperties;
import com.stockastic.identity.config.RefreshCookieFactory;
import com.stockastic.identity.controller.AuthenticationController;
import com.stockastic.identity.dto.response.AuthenticatedUserResponse;
import com.stockastic.identity.dto.response.LoginResponse;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.exception.GlobalExceptionHandler;
import com.stockastic.identity.exception.InvalidCredentialsException;
import com.stockastic.identity.exception.LoginRateLimitedException;
import com.stockastic.identity.service.IdentityAuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class IdentityLoginContractTest {
    private MockMvc mockMvc;
    private IdentityAuthenticationService service;

    @BeforeEach
    void setUp() {
        service = mock(IdentityAuthenticationService.class);
        when(service.authenticate(any(), any(), any())).thenReturn(new IdentityAuthenticationService.AuthenticatedLogin(
                new LoginResponse("access-token", "Bearer", 900,
                        new AuthenticatedUserResponse(UUID.fromString("11111111-1111-1111-1111-111111111111"), "INVESTOR", "ACTIVE")),
                "opaque-refresh-token"));
        ObjectMapper objectMapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
        LoginSessionProperties properties = new LoginSessionProperties(
                "refresh", "/api/v1/identity/auth", false, Duration.ofDays(30), Duration.ofMinutes(15), 5);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthenticationController(service,
                        new RefreshCookieFactory(properties)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    @Test
    void returnsOnlyApprovedAccessContextAndProtectedRefreshCookie() throws Exception {
        mockMvc.perform(login())
                .andExpect(status().isOk())
                .andExpect(header().exists(CorrelationIdFilter.HEADER_NAME))
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("refresh=opaque-refresh-token"),
                        org.hamcrest.Matchers.containsString("Path=/api/v1/identity/auth"),
                        org.hamcrest.Matchers.containsString("HttpOnly"),
                        org.hamcrest.Matchers.containsString("SameSite=Lax"))))
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }

    @Test
    void returnsStableValidationAndAuthenticationFailureEnvelopes() throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"identifier\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        doThrow(new InvalidCredentialsException()).when(service).authenticate(any(), any(), any());
        mockMvc.perform(login()).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.retryable").value(false));
        doThrow(new LoginRateLimitedException()).when(service).authenticate(any(), any(), any());
        mockMvc.perform(login()).andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("RATE_LIMITED"))
                .andExpect(jsonPath("$.retryable").value(true));
        doThrow(new AuthenticationUnavailableException()).when(service).authenticate(any(), any(), any());
        mockMvc.perform(login()).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("AUTHENTICATION_UNAVAILABLE"))
                .andExpect(jsonPath("$.retryable").value(true));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login() {
        return post("/api/v1/identity/auth/login").header(CorrelationIdFilter.HEADER_NAME, "login-correlation")
                .contentType(MediaType.APPLICATION_JSON).content("{\"identifier\":\"investor@example.com\",\"password\":\"ValidPassword!123\"}");
    }
}
