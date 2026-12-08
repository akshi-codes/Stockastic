package com.stockastic.identity.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.UUID;

import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.config.LoginSessionProperties;
import com.stockastic.identity.config.RefreshCookieFactory;
import com.stockastic.identity.config.RefreshOriginValidator;
import com.stockastic.identity.controller.AuthenticationController;
import com.stockastic.identity.dto.response.AuthenticatedUserResponse;
import com.stockastic.identity.dto.response.LoginResponse;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.exception.GlobalExceptionHandler;
import com.stockastic.identity.exception.RefreshOriginDeniedException;
import com.stockastic.identity.service.IdentityAuthenticationService;
import com.stockastic.identity.service.IdentitySessionService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class IdentityRefreshContractTest {
    private MockMvc mockMvc;
    private IdentitySessionService service;
    private RefreshOriginValidator originValidator;

    @BeforeEach
    void setUp() {
        service = mock(IdentitySessionService.class);
        originValidator = mock(RefreshOriginValidator.class);
        RefreshCookieFactory cookies = new RefreshCookieFactory(new LoginSessionProperties(
                "refresh", "/api/v1/identity/auth", false, Duration.ofDays(30), Duration.ofMinutes(15), 5));
        LoginResponse response = new LoginResponse("access", "Bearer", 900,
                new AuthenticatedUserResponse(UUID.randomUUID(), "INVESTOR", "ACTIVE"));
        when(service.refresh(anyString(), anyString())).thenReturn(IdentitySessionService.RefreshResult.rotated(response, "replacement"));
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthenticationController(
                        mock(IdentityAuthenticationService.class), cookies, service, originValidator))
                .setControllerAdvice(new GlobalExceptionHandler(cookies))
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    @Test
    void returnsLoginCompatibleBodyReplacementCookieAndNoStore() throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/refresh").cookie(new Cookie("refresh", "presented")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("refresh=replacement")))
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }

    @Test
    void rejectsBodyOriginAndMissingOrReusedCredentialsSafely() throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/refresh").cookie(new Cookie("refresh", "presented"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        doThrow(new RefreshOriginDeniedException()).when(originValidator).validate(any());
        mockMvc.perform(post("/api/v1/identity/auth/refresh").cookie(new Cookie("refresh", "presented")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));

        org.mockito.Mockito.reset(originValidator);
        mockMvc.perform(post("/api/v1/identity/auth/refresh"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("SESSION_INVALID"))
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("Max-Age=0")));

        when(service.refresh(anyString(), anyString())).thenReturn(IdentitySessionService.RefreshResult.rejected());
        mockMvc.perform(post("/api/v1/identity/auth/refresh").cookie(new Cookie("refresh", "reused")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("SESSION_INVALID"));
    }

    @Test
    void mapsAmbiguousPersistenceOrAuditFailureTo503() throws Exception {
        when(service.refresh(anyString(), anyString())).thenThrow(new AuthenticationUnavailableException());
        mockMvc.perform(post("/api/v1/identity/auth/refresh").cookie(new Cookie("refresh", "presented")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_UNAVAILABLE"));
    }
}
