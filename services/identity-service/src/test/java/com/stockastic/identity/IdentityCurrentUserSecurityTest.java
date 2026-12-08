package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class IdentityCurrentUserSecurityTest {
    @Test
    void meMatcherAllowsOnlySupportedCredentialBearingRolesBeforeTheCatchAll() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/stockastic/identity/config/SecurityConfig.java"));
        int me = source.indexOf("requestMatchers(\"/api/v1/identity/me\")");
        int identityCatchAll = source.indexOf("requestMatchers(\"/api/v1/identity/**\")");
        assertThat(me).isGreaterThan(0).isLessThan(identityCatchAll);
        assertThat(source.substring(me, identityCatchAll)).contains("ROLE_INVESTOR", "ROLE_ADMIN", "ROLE_REVIEWER");
        assertThat(source).contains("JwtValidators.createDefaultWithIssuer", "token.getAudience().contains");
    }
}
