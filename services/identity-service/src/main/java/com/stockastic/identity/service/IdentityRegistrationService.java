package com.stockastic.identity.service;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.stockastic.identity.audit.AuditAction;
import com.stockastic.identity.audit.AuditEventCommand;
import com.stockastic.identity.audit.AuditEventService;
import com.stockastic.identity.config.ConsentPolicyProperties;
import com.stockastic.identity.dto.request.RegistrationConsentRequest;
import com.stockastic.identity.dto.request.RegistrationRequest;
import com.stockastic.identity.entity.RegistrationConsentEntity;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.entity.UserCredentialEntity;
import com.stockastic.identity.exception.ConsentPolicyViolationException;
import com.stockastic.identity.exception.DuplicateRegistrationException;
import com.stockastic.identity.mapper.RegistrationMapper;
import com.stockastic.identity.repository.RegistrationConsentRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.repository.UserCredentialRepository;
import com.stockastic.identity.dto.response.RegistrationResponse;
import com.stockastic.identity.dto.response.RegistrationPolicyResponse;
import com.stockastic.identity.dto.response.RegistrationStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.context.ApplicationEventPublisher;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("database")
@RequiredArgsConstructor
public class IdentityRegistrationService {
    private static final Set<String> REQUIRED_CONSENTS = Set.of("TERMS_OF_SERVICE", "PRIVACY_NOTICE");

    private final UserAccountRepository accountRepository;
    private final UserCredentialRepository credentialRepository;
    private final RegistrationConsentRepository consentRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConsentPolicyProperties consentPolicyProperties;
    private final RegistrationMapper registrationMapper;
    private final ObjectProvider<AuditEventService> auditEventService;
    private final WalletProvisioningStore walletProvisioning;
    private final ApplicationEventPublisher events;

    @Transactional
    public RegistrationResponse register(RegistrationRequest request) {
        String email = normalizeEmail(request.email());
        String mobile = normalizeMobile(request.mobile());
        validateConsents(request.consents());
        if (accountRepository.existsByEmailNormalized(email)
                || accountRepository.existsByMobileNormalized(mobile)) {
            recordFailure("DUPLICATE_REGISTRATION");
            throw new DuplicateRegistrationException();
        }

        UUID userId = UUID.randomUUID();
        UserAccountEntity account = new UserAccountEntity(userId, email, mobile, request.fullName().trim());
        try {
            accountRepository.save(account);
            credentialRepository.save(new UserCredentialEntity(
                    userId,
                    passwordEncoder.encode(request.password()),
                    "bcrypt"));
            request.consents().forEach(consent -> consentRepository.save(new RegistrationConsentEntity(
                    UUID.randomUUID(), userId, consent.consentType(), consent.documentVersion().trim())));
            recordAudit(userId);
            walletProvisioning.enqueue(userId, registrationCorrelationId());
            events.publishEvent(new WalletProvisioningDispatcher.Registered(userId));
            return registrationMapper.toResponse(account);
        } catch (DataIntegrityViolationException exception) {
            recordFailure("DUPLICATE_REGISTRATION");
            throw new DuplicateRegistrationException();
        }
    }

    private UUID registrationCorrelationId() {
        try {
            return UUID.fromString(MDC.get("correlationId"));
        } catch (IllegalArgumentException | NullPointerException exception) {
            return UUID.randomUUID();
        }
    }

    public RegistrationPolicyResponse registrationPolicy() {
        return new RegistrationPolicyResponse(
                consentPolicyProperties.termsOfServiceVersion(),
                consentPolicyProperties.privacyNoticeVersion());
    }

    @Transactional(readOnly = true)
    public RegistrationStatusResponse registrationStatus(String email, String mobile) {
        String normalizedEmail = normalizeEmail(email);
        String normalizedMobile = normalizeMobile(mobile);
        boolean owned = accountRepository.existsByEmailNormalized(normalizedEmail)
                || accountRepository.existsByMobileNormalized(normalizedMobile);
        return new RegistrationStatusResponse(owned ? "ALREADY_REGISTERED" : "NOT_REGISTERED");
    }

    private void validateConsents(java.util.List<RegistrationConsentRequest> consents) {
        Set<String> types = new HashSet<>();
        for (RegistrationConsentRequest consent : consents) {
            if (!types.add(consent.consentType())) {
                throw new ConsentPolicyViolationException("Each required consent must be supplied exactly once.");
            }
            String expected = consentPolicyProperties.currentVersion(consent.consentType());
            if (expected == null || !expected.equals(consent.documentVersion().trim())) {
                throw new ConsentPolicyViolationException("Consent version is not current.");
            }
        }
        if (!types.equals(REQUIRED_CONSENTS)) {
            throw new ConsentPolicyViolationException("Terms of service and privacy notice consent are required.");
        }
    }

    private void recordAudit(UUID userId) {
        AuditEventService service = auditEventService.getIfAvailable();
        if (service == null) {
            return;
        }
        service.record(new AuditEventCommand(
                "anonymous",
                null,
                AuditAction.REGISTRATION_SUCCEEDED.value(),
                "user_account",
                userId,
                "SUCCESS",
                "REGISTRATION_COMMITTED",
                UUID.randomUUID(),
                "registration",
                "registration",
                Map.of(),
                Map.of("status", "ACTIVE"),
                Map.of("source", "public-registration"),
                java.time.Instant.now()));
    }

    private void recordFailure(String reasonCode) {
        AuditEventService service = auditEventService.getIfAvailable();
        if (service == null) {
            return;
        }
        service.recordFailure(new AuditEventCommand(
                "anonymous", null, AuditAction.REGISTRATION_FAILED.value(), "user_account", null,
                "FAILURE", reasonCode, UUID.randomUUID(), "registration", "registration",
                Map.of(), Map.of("status", "NOT_CREATED"), Map.of("source", "public-registration"),
                java.time.Instant.now()));
    }

    public static String normalizeEmail(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeMobile(String value) {
        return value.trim();
    }
}
