package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import com.stockastic.identity.dto.request.RegistrationConsentRequest;
import com.stockastic.identity.dto.request.RegistrationRequest;
import com.stockastic.identity.dto.response.RegistrationResponse;
import com.stockastic.identity.repository.RegistrationConsentRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.repository.UserCredentialRepository;
import com.stockastic.identity.service.IdentityRegistrationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Enable with -Dpostgres.integration-tests=true against an isolated PostgreSQL database. */
@SpringBootTest(properties = "logging.structured.format.console=logstash")
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class IdentityRegistrationPostgresIntegrationTest {
    @Autowired
    private IdentityRegistrationService registrationService;

    @Autowired
    private UserAccountRepository accountRepository;

    @Autowired
    private UserCredentialRepository credentialRepository;

    @Autowired
    private RegistrationConsentRepository consentRepository;

    @Test
    void persistsOneAccountCredentialAndRequiredConsents() {
        String suffix = UUID.randomUUID().toString();
        String email = "postgres-" + suffix + "@example.com";
        String mobile = "+919" + suffix.replace("-", "").substring(0, 9);

        RegistrationResponse response = registrationService.register(request(email, mobile));

        assertThat(response.userId()).isNotNull();
        assertThat(response.role()).isEqualTo("INVESTOR");
        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
        assertThat(response.kycStatus()).isEqualTo("NOT_SUBMITTED");
        assertThat(accountRepository.countByEmailNormalized(email)).isEqualTo(1);
        assertThat(credentialRepository.findById(response.userId())).isPresent();
        assertThat(consentRepository.countByUserId(response.userId())).isEqualTo(2);

        cleanup(response.userId());
    }

    private RegistrationRequest request(String email, String mobile) {
        return new RegistrationRequest(email, mobile, "ValidPassword!123", "Postgres Investor", List.of(
                new RegistrationConsentRequest("TERMS_OF_SERVICE", "2026-08"),
                new RegistrationConsentRequest("PRIVACY_NOTICE", "2026-08")));
    }

    private void cleanup(UUID userId) {
        consentRepository.deleteByUserId(userId);
        credentialRepository.deleteByUserId(userId);
        accountRepository.deleteById(userId);
    }
}
