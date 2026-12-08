package com.stockastic.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.UUID;

import com.stockastic.identity.config.ConsentPolicyProperties;
import com.stockastic.identity.dto.request.RegistrationConsentRequest;
import com.stockastic.identity.dto.request.RegistrationRequest;
import com.stockastic.identity.dto.response.RegistrationResponse;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.mapper.RegistrationMapper;
import com.stockastic.identity.repository.RegistrationConsentRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.repository.UserCredentialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import com.stockastic.identity.exception.DuplicateRegistrationException;

class IdentityRegistrationServiceTest {
    private final UserAccountRepository accountRepository = mock(UserAccountRepository.class);
    private final UserCredentialRepository credentialRepository = mock(UserCredentialRepository.class);
    private final RegistrationConsentRepository consentRepository = mock(RegistrationConsentRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final ObjectProvider<com.stockastic.identity.audit.AuditEventService> auditProvider = mock(ObjectProvider.class);
    private IdentityRegistrationService service;
    private final WalletProvisioningStore provisioning = mock(WalletProvisioningStore.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);

    @BeforeEach
    void setUp() {
        when(accountRepository.existsByEmailNormalized(anyString())).thenReturn(false);
        when(accountRepository.existsByMobileNormalized(anyString())).thenReturn(false);
        when(passwordEncoder.encode("ValidPassword!123")).thenReturn("$2a$12$protected");
        when(auditProvider.getIfAvailable()).thenReturn(null);
        service = new IdentityRegistrationService(
                accountRepository,
                credentialRepository,
                consentRepository,
                passwordEncoder,
                new ConsentPolicyProperties("2026-08", "2026-08"),
                new RegistrationMapper(),
                auditProvider, provisioning, events);
    }

    @Test
    void normalizesIdentityHashesPasswordAndInitializesSafeState() {
        RegistrationResponse response = service.register(new RegistrationRequest(
                "  Investor@Example.com ", "+919876543210", "ValidPassword!123", " Asha Rao ", consents()));

        assertThat(response.role()).isEqualTo("INVESTOR");
        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
        assertThat(response.kycStatus()).isEqualTo("NOT_SUBMITTED");
        verify(accountRepository).save(argThat(account -> account.getEmailNormalized().equals("investor@example.com")
                && account.getMobileNormalized().equals("+919876543210")
                && account.getFullName().equals("Asha Rao")));
        verify(passwordEncoder).encode("ValidPassword!123");
        verify(credentialRepository).save(argThat(credential -> credential.getPasswordHash().equals("$2a$12$protected")));
        verify(consentRepository, times(2)).save(any());
        verify(provisioning).enqueue(eq(response.userId()), any(UUID.class));
        verify(events).publishEvent(new WalletProvisioningDispatcher.Registered(response.userId()));
    }

    @Test
    void duplicateRegistrationDoesNotQueueOrPublishWalletCreation() {
        when(accountRepository.existsByEmailNormalized(anyString())).thenReturn(true);
        assertThatThrownBy(() -> service.register(new RegistrationRequest(
                "investor@example.com", "+919876543210", "ValidPassword!123", "Investor", consents())))
                .isInstanceOf(DuplicateRegistrationException.class);
        verifyNoInteractions(provisioning, events);
    }

    @Test
    void failedIntentPersistencePreventsSuccessfulRegistration() {
        doThrow(new IllegalStateException("store unavailable")).when(provisioning).enqueue(any(), any());
        assertThatThrownBy(() -> service.register(new RegistrationRequest(
                "investor@example.com", "+919876543210", "ValidPassword!123", "Investor", consents())))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(events);
    }

    private List<RegistrationConsentRequest> consents() {
        return List.of(
                new RegistrationConsentRequest("TERMS_OF_SERVICE", "2026-08"),
                new RegistrationConsentRequest("PRIVACY_NOTICE", "2026-08"));
    }
}
