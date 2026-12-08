package com.stockastic.identity.contract;

import static com.stockastic.identity.support.SessionTestFixtures.ADMIN_ID;
import static com.stockastic.identity.support.SessionTestFixtures.jwt;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.config.LoginSessionProperties;
import com.stockastic.identity.config.RefreshCookieFactory;
import com.stockastic.identity.controller.CurrentUserController;
import com.stockastic.identity.dto.response.CurrentUserResponse;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.exception.CurrentUserForbiddenException;
import com.stockastic.identity.exception.CurrentUserUnauthorizedException;
import com.stockastic.identity.exception.GlobalExceptionHandler;
import com.stockastic.identity.service.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

class IdentityCurrentUserContractTest {
    private CurrentUserService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(CurrentUserService.class);
        when(service.getCurrentUser(any(), any())).thenReturn(
                new CurrentUserResponse(ADMIN_ID, "ADMIN", "ACTIVE", null, null, null));
        RefreshCookieFactory cookies = new RefreshCookieFactory(new LoginSessionProperties(
                "refresh", "/api/v1/identity/auth", false, Duration.ofDays(30), Duration.ofMinutes(15), 5));
        Jwt principal = jwt(ADMIN_ID, "ADMIN");
        HandlerMethodArgumentResolver jwtResolver = new HandlerMethodArgumentResolver() {
            @Override public boolean supportsParameter(MethodParameter parameter) { return parameter.getParameterType().equals(Jwt.class); }
            @Override public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer container,
                    NativeWebRequest request, org.springframework.web.bind.support.WebDataBinderFactory factory) { return principal; }
        };
        mockMvc = MockMvcBuilders.standaloneSetup(new CurrentUserController(service))
                .setCustomArgumentResolvers(jwtResolver)
                .setControllerAdvice(new GlobalExceptionHandler(cookies))
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    @Test
    void returnsTheExactFlatSixFieldDtoWithoutCookieMutation() throws Exception {
        mockMvc.perform(get("/api/v1/identity/me"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andExpect(jsonPath("$.userId").value(ADMIN_ID.toString()))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.kycStatus").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.tradingEligible").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.reviewRequired").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void preservesStable401403And503Contracts() throws Exception {
        doThrow(new CurrentUserUnauthorizedException()).when(service).getCurrentUser(any(), any());
        mockMvc.perform(get("/api/v1/identity/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        org.mockito.Mockito.reset(service);
        doThrow(new CurrentUserForbiddenException()).when(service).getCurrentUser(any(), any());
        mockMvc.perform(get("/api/v1/identity/me")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        org.mockito.Mockito.reset(service);
        doThrow(new AuthenticationUnavailableException()).when(service).getCurrentUser(any(), any());
        mockMvc.perform(get("/api/v1/identity/me")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_UNAVAILABLE"));
    }
}
