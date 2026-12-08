package com.stockastic.identity.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class IdentitySessionFailureContractTest {
    @Test
    void terminalSessionResponsesAreGenericNoStoreAndCredentialFree() throws Exception {
        String errors = Files.readString(Path.of(
                "src/main/java/com/stockastic/identity/exception/GlobalExceptionHandler.java"));
        String refresh = Files.readString(Path.of(
                "src/main/java/com/stockastic/identity/controller/AuthenticationController.java"));
        String currentUser = Files.readString(Path.of(
                "src/main/java/com/stockastic/identity/controller/CurrentUserController.java"));

        assertThat(errors).contains("SESSION_INVALID", "UNAUTHORIZED", "FORBIDDEN", "AUTHENTICATION_UNAVAILABLE", "no-store");
        assertThat(errors).contains("refreshCookieFactory.expired");
        assertThat(refresh).contains("RefreshResult.Status.REJECTED");
        assertThat(currentUser).contains("HttpHeaders.CACHE_CONTROL", "no-store").doesNotContain("Set-Cookie");
        assertThat(errors).doesNotContain("tokenHash", "Authorization value", "refresh token");
    }
}
