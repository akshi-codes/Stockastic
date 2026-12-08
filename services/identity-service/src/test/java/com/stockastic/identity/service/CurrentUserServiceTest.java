package com.stockastic.identity.service;

import static com.stockastic.identity.support.SessionTestFixtures.ADMIN_ID;
import static com.stockastic.identity.support.SessionTestFixtures.INVESTOR_ID;
import static com.stockastic.identity.support.SessionTestFixtures.REVIEWER_ID;
import static com.stockastic.identity.support.SessionTestFixtures.account;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import com.stockastic.identity.audit.AuditEventService;
import com.stockastic.identity.dto.response.CurrentUserResponse;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.exception.CurrentUserForbiddenException;
import com.stockastic.identity.exception.CurrentUserUnauthorizedException;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.service.impl.CurrentUserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CurrentUserServiceTest {
    private UserAccountRepository accounts;
    private AuditEventService audit;
    private SessionMetrics metrics;
    private CurrentUserService service;

    @BeforeEach
    void setUp() {
        accounts = mock(UserAccountRepository.class);
        audit = mock(AuditEventService.class);
        metrics = mock(SessionMetrics.class);
        service = new CurrentUserServiceImpl(accounts, audit, metrics);
    }

    @Test
    void mapsInvestorKycDecisionMatrix() {
        assertInvestor("APPROVED", true, false);
        assertInvestor("PENDING", false, true);
        assertInvestor("NOT_SUBMITTED", false, false);
        assertInvestor("REJECTED", false, false);
    }

    @Test
    void keepsInvestorOnlyFieldsNullForAdminAndReviewer() {
        var admin = account(ADMIN_ID, "ADMIN", "ACTIVE", null);
        var reviewer = account(REVIEWER_ID, "REVIEWER", "ACTIVE", null);
        when(accounts.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(accounts.findById(REVIEWER_ID)).thenReturn(Optional.of(reviewer));
        assertThat(service.getCurrentUser(ADMIN_ID, "correlation"))
                .extracting(CurrentUserResponse::kycStatus, CurrentUserResponse::tradingEligible, CurrentUserResponse::reviewRequired)
                .containsExactly(null, null, null);
        assertThat(service.getCurrentUser(REVIEWER_ID, "correlation").role()).isEqualTo("REVIEWER");
    }

    @Test
    void classifiesMissingDeniedAndUnsupportedIdentityExactly() {
        UUID missing = UUID.randomUUID();
        when(accounts.findById(missing)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getCurrentUser(missing, "correlation"))
                .isInstanceOf(CurrentUserUnauthorizedException.class);
        verify(metrics).currentUser("unauthorized", "missing_account");

        var deleted = account(INVESTOR_ID, "INVESTOR", "DELETED", "APPROVED");
        when(accounts.findById(INVESTOR_ID)).thenReturn(Optional.of(deleted));
        assertThatThrownBy(() -> service.getCurrentUser(INVESTOR_ID, "correlation"))
                .isInstanceOf(CurrentUserForbiddenException.class);

        var unsupported = account(INVESTOR_ID, "UNKNOWN", "ACTIVE", "APPROVED");
        when(accounts.findById(INVESTOR_ID)).thenReturn(Optional.of(unsupported));
        assertThatThrownBy(() -> service.getCurrentUser(INVESTOR_ID, "correlation"))
                .isInstanceOf(AuthenticationUnavailableException.class);
        verify(audit, org.mockito.Mockito.atLeastOnce()).recordFailure(any());
    }

    private void assertInvestor(String kyc, boolean tradingEligible, boolean reviewRequired) {
        var investor = account(INVESTOR_ID, "INVESTOR", "ACTIVE", kyc);
        when(accounts.findById(INVESTOR_ID)).thenReturn(Optional.of(investor));
        CurrentUserResponse response = service.getCurrentUser(INVESTOR_ID, "correlation");
        assertThat(response.tradingEligible()).isEqualTo(tradingEligible);
        assertThat(response.reviewRequired()).isEqualTo(reviewRequired);
    }
}
