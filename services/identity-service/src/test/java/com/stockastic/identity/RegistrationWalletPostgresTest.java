package com.stockastic.identity;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;

import com.stockastic.identity.dto.request.RegistrationConsentRequest;
import com.stockastic.identity.dto.request.RegistrationRequest;
import com.stockastic.identity.exception.DuplicateRegistrationException;
import com.stockastic.identity.service.IdentityRegistrationService;
import com.stockastic.identity.service.PortfolioWalletClient;
import com.stockastic.identity.service.WalletProvisioningStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@EnabledIfSystemProperty(named = "wallet.postgres.tests", matches = "true")
@ActiveProfiles("database")
@SpringBootTest(properties = {
        "spring.config.import=",
        "logging.structured.format.console=logstash",
        "spring.datasource.url=${WALLET_TEST_DB_URL}",
        "spring.datasource.username=${WALLET_TEST_DB_USERNAME}",
        "spring.datasource.password=${WALLET_TEST_DB_PASSWORD}",
        "eureka.client.enabled=false", "spring.cloud.discovery.enabled=false",
        "security.jwt.allow-ephemeral-signing=true", "security.jwt.signing-jwk=",
        "stockastic.security.internal.enabled=false", "security.gateway.only-enabled=false",
        "identity.portfolio.sweep-delay-ms=3600000"
})
class RegistrationWalletPostgresTest {
    @Autowired IdentityRegistrationService registration;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired PlatformTransactionManager transactions;
    @MockitoBean PortfolioWalletClient client;

    @Test
    void committedAccountIsVisibleToAnotherConnectionBeforeWalletCall() throws Exception {
        when(client.provision(any())).thenAnswer(invocation -> {
            var intent = invocation.getArgument(0, WalletProvisioningStore.Intent.class);
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement("SELECT count(*) FROM identity.user_account WHERE user_id = ?")) {
                statement.setObject(1, intent.userId());
                try (var rows = statement.executeQuery()) {
                    rows.next();
                    assertThat(rows.getInt(1)).isEqualTo(1);
                }
            }
            return PortfolioWalletClient.Outcome.CREATED;
        });
        var response = registration.register(request());
        verify(client, times(1)).provision(any());
        assertThat(state(response.userId())).isEqualTo("SUCCEEDED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.audit_log WHERE entity_id = ? AND action LIKE 'wallet-provisioning.%'",
                Integer.class, response.userId())).isEqualTo(3);
    }

    @Test
    void portfolioFailureKeepsCommittedAccountAndRecordsRecovery() {
        when(client.provision(any())).thenReturn(PortfolioWalletClient.Outcome.AMBIGUOUS_TRANSPORT);
        var request = request();
        var response = registration.register(request);
        assertThat(state(response.userId())).isEqualTo("RECONCILIATION_REQUIRED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.user_account WHERE user_id = ?", Integer.class, response.userId())).isEqualTo(1);
        assertThatThrownBy(() -> registration.register(request)).isInstanceOf(DuplicateRegistrationException.class);
        verify(client, times(1)).provision(any());
    }

    @Test
    void outerTransactionRollbackCreatesNeitherIntentNorWallet() {
        UUID[] userId = new UUID[1];
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            userId[0] = registration.register(request()).userId();
            verifyNoInteractions(client);
            status.setRollbackOnly();
        });
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.wallet_provisioning WHERE user_id = ?", Integer.class, userId[0])).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.user_account WHERE user_id = ?", Integer.class, userId[0])).isZero();
        verifyNoInteractions(client);
    }

    private String state(UUID id) {
        return jdbc.queryForObject("SELECT state FROM identity.wallet_provisioning WHERE user_id = ?", String.class, id);
    }

    private RegistrationRequest request() {
        var policy = registration.registrationPolicy();
        String suffix = UUID.randomUUID().toString();
        String digits = Long.toString(Math.abs(UUID.randomUUID().getMostSignificantBits())).substring(0, 9);
        return new RegistrationRequest("wallet-" + suffix + "@example.test", "+919" + digits,
                "ValidPassword!123", "Test Investor", List.of(
                new RegistrationConsentRequest("TERMS_OF_SERVICE", policy.termsOfServiceVersion()),
                new RegistrationConsentRequest("PRIVACY_NOTICE", policy.privacyNoticeVersion())));
    }
}
