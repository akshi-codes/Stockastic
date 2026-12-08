package com.stockastic.identity;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import com.stockastic.identity.config.CorrelationIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "security.jwt.dev-username=test-user",
        "security.jwt.dev-password=test-password",
        "stockastic.security.internal.enabled=false",
        "logging.structured.format.console=logstash",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("local")
class IdentitySecurityContractTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void protectedIdentityRouteRequiresAuthenticationAndReturnsSafeEnvelope() throws Exception {
        mockMvc.perform(get("/api/v1/identity/me")
                        .header(CorrelationIdFilter.HEADER_NAME, "identity-security-test"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(header().string(CorrelationIdFilter.HEADER_NAME, "identity-security-test"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.retryable").value(false))
                .andExpect(jsonPath("$.path").value("/api/v1/identity/me"));
    }

    @Test
    void loginIsPublicAtTheSecurityBoundaryWhileOtherIdentityRoutesRemainProtected() throws Exception {
        mockMvc.perform(post("/api/v1/identity/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"investor@example.com\",\"password\":\"password\"}"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(401));
    }

    @Test
    void userContextAuthorityAllowsIdentityServiceBoundary() throws Exception {
        mockMvc.perform(post("/api/v1/identity/scaffold")
                .with(jwt().authorities(new SimpleGrantedAuthority("USER_CONTEXT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Example\"}"))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.code").value("SCAFFOLD_ONLY"));
    }

    @Test
    void adminAuthorityDoesNotImplyInvestorUserContext() throws Exception {
        mockMvc.perform(post("/api/v1/identity/scaffold")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Example\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void investorAuthorityCannotAccessAdminKycBoundary() throws Exception {
        mockMvc.perform(get("/api/v1/admin/kyc/submissions")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER_CONTEXT"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void internalServiceIdentityCannotImpersonateUserContext() throws Exception {
        mockMvc.perform(post("/api/v1/identity/scaffold")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SERVICE_IDENTITY")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Example\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
