package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.stockastic.identity.dto.request.RegistrationConsentRequest;
import com.stockastic.identity.dto.request.RegistrationRequest;
import com.stockastic.identity.dto.response.RegistrationResponse;
import com.stockastic.identity.exception.DuplicateRegistrationException;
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
class IdentityRegistrationConcurrencyTest {
    @Autowired
    private IdentityRegistrationService registrationService;

    @Autowired
    private UserAccountRepository accountRepository;

    @Autowired
    private UserCredentialRepository credentialRepository;

    @Autowired
    private RegistrationConsentRepository consentRepository;

    @Test
    void equivalentConcurrentRegistrationsLeaveOneAuthoritativeAccount() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String email = "concurrent-" + suffix + "@example.com";
        String mobile = "+919" + suffix.replace("-", "").substring(0, 9);
        RegistrationRequest request = new RegistrationRequest(email, mobile, "ValidPassword!123", "Concurrent Investor", List.of(
                new RegistrationConsentRequest("TERMS_OF_SERVICE", "2026-08"),
                new RegistrationConsentRequest("PRIVACY_NOTICE", "2026-08")));
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Future<Object>> futures = new ArrayList<>();
        for (int index = 0; index < 2; index++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    return registrationService.register(request);
                } catch (DuplicateRegistrationException exception) {
                    return exception;
                }
            }));
        }
        ready.await();
        start.countDown();

        List<Object> outcomes = List.of(futures.get(0).get(), futures.get(1).get());
        executor.shutdownNow();

        assertThat(outcomes.stream().filter(RegistrationResponse.class::isInstance)).hasSize(1);
        assertThat(outcomes.stream().filter(DuplicateRegistrationException.class::isInstance)).hasSize(1);
        assertThat(accountRepository.countByEmailNormalized(email)).isEqualTo(1);

        RegistrationResponse success = (RegistrationResponse) outcomes.stream()
                .filter(RegistrationResponse.class::isInstance)
                .findFirst()
                .orElseThrow();
        assertThat(consentRepository.countByUserId(success.userId())).isEqualTo(2);
        cleanup(success.userId());
    }

    private void cleanup(UUID userId) {
        consentRepository.deleteByUserId(userId);
        credentialRepository.deleteByUserId(userId);
        accountRepository.deleteById(userId);
    }
}
