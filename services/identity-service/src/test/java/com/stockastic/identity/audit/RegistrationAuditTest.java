package com.stockastic.identity.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;

class RegistrationAuditTest {
    @Test
    void registrationActionsAndRedactionDoNotExposeSecrets() {
        assertThat(AuditAction.REGISTRATION_SUCCEEDED.value()).isEqualTo("registration.succeeded");
        assertThat(AuditAction.REGISTRATION_FAILED.value()).isEqualTo("registration.failed");
        AuditRedactor redactor = new AuditRedactor();
        assertThat(redactor.metadata(Map.of("source", "public-registration", "password", "secret")))
                .containsExactly(Map.entry("source", "public-registration"));
    }

    @Test
    void recordsSafeFailureEvidenceForDuplicateDependencyAndUncertainOutcomes() {
        AuditLogRepository repository = mock(AuditLogRepository.class);
        AuditEventService service = new AuditEventService(repository, new AuditRedactor());
        ArgumentCaptor<AuditLogEntity> captor = ArgumentCaptor.forClass(AuditLogEntity.class);
        List.of("DUPLICATE_REGISTRATION", "DEPENDENCY_UNAVAILABLE", "UNCERTAIN_OUTCOME")
                .forEach(reason -> service.recordFailure(failureCommand(reason)));

        verify(repository, times(3)).saveAndFlush(captor.capture());
        assertThat(captor.getAllValues()).extracting(AuditLogEntity::getAction)
                .containsOnly("registration.failed");
        assertThat(captor.getAllValues()).extracting(AuditLogEntity::getReasonCode)
                .containsExactly("DUPLICATE_REGISTRATION", "DEPENDENCY_UNAVAILABLE", "UNCERTAIN_OUTCOME");
        captor.getAllValues().forEach(event -> {
            assertThat(event.getOutcome()).isEqualTo("FAILURE");
            assertThat(event.getMetadata()).doesNotContainValue("secret");
            assertThat(event.getAfterData()).doesNotContainValue("secret");
        });
    }

    private AuditEventCommand failureCommand(String reason) {
        return new AuditEventCommand(
                "anonymous", null, AuditAction.REGISTRATION_FAILED.value(), "user_account", null,
                "FAILURE", reason, UUID.randomUUID(), "registration", "registration", Map.of(),
                Map.of("source", "public-registration", "password", "secret", "token", "secret"),
                Map.of("status", "NOT_CREATED", "credential", "secret"), Instant.now());
    }
}
