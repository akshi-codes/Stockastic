package com.stockastic.tradingservice.eligibility;

import com.stockastic.tradingservice.dto.request.OrderPreviewRequest;
import com.stockastic.tradingservice.exception.EligibilityBusinessException;
import com.stockastic.tradingservice.integration.DependencyRequestMetadata;
import com.stockastic.tradingservice.integration.DependencyUnavailableException;
import com.stockastic.tradingservice.integration.identity.IdentityEligibilityClient;
import com.stockastic.tradingservice.integration.marketdata.MarketStockEligibilityClient;
import com.stockastic.tradingservice.security.AuthenticatedSubjectResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Identity-first, fail-closed eligibility orchestration shared by preview and future submit. */
@Service
public class EligibilityGuardImpl implements EligibilityGuard {
    private final AuthenticatedSubjectResolver subjectResolver;
    private final IdentityEligibilityClient identityClient;
    private final MarketStockEligibilityClient marketDataClient;

    public EligibilityGuardImpl(AuthenticatedSubjectResolver subjectResolver,
                                 IdentityEligibilityClient identityClient,
                                 MarketStockEligibilityClient marketDataClient) {
        this.subjectResolver = subjectResolver;
        this.identityClient = identityClient;
        this.marketDataClient = marketDataClient;
    }

    @Override
    public EligibilityEvaluation evaluate(OrderPreviewRequest request) {
        AuthenticatedSubject subject = subjectResolver.resolve();
        DependencyRequestMetadata metadata = new DependencyRequestMetadata(subject.correlationId());
        IdentityEligibilityDecision identity = requireTrustedIdentity(
                identityClient.getEligibility(subject, metadata), subject);

        if (!identity.isEligibleFor(subject.userId())) {
            throw accountIneligible();
        }

        StockEligibilityDecision stock = requireTrustedStock(
                marketDataClient.getEligibility(request.stockId(), metadata), request);
        if (!stock.exists()) {
            throw stockNotFound();
        }
        if (!stock.isEligibleFor(request.stockId())) {
            throw stockNotTradable();
        }
        return new EligibilityEvaluation(EligibilityDecision.ELIGIBLE, subject, identity, stock, null);
    }

    private EligibilityBusinessException accountIneligible() {
        return new EligibilityBusinessException(HttpStatus.FORBIDDEN,
                "TRADING_ACCOUNT_INELIGIBLE", "The investor account is not eligible for trading.", false);
    }

    private EligibilityBusinessException stockNotFound() {
        return new EligibilityBusinessException(HttpStatus.NOT_FOUND,
                "STOCK_NOT_FOUND", "The requested stock could not be found.", false);
    }

    private EligibilityBusinessException stockNotTradable() {
        return new EligibilityBusinessException(HttpStatus.FORBIDDEN,
                "STOCK_NOT_TRADABLE", "The requested stock is not tradable.", false);
    }

    private IdentityEligibilityDecision requireTrustedIdentity(IdentityEligibilityDecision decision,
                                                                 AuthenticatedSubject subject) {
        if (decision == null || decision.userId() == null || decision.role() == null
                || decision.accountStatus() == null || decision.kycStatus() == null) {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.INVALID_RESPONSE);
        }
        if (!subject.userId().equals(decision.userId())) {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.CONTRADICTORY_RESPONSE);
        }
        return decision;
    }

    private StockEligibilityDecision requireTrustedStock(StockEligibilityDecision decision,
                                                           OrderPreviewRequest request) {
        if (decision == null || decision.stockId() == null || decision.freshness() == null) {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.INVALID_RESPONSE);
        }
        if (!request.stockId().equals(decision.stockId())) {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.CONTRADICTORY_RESPONSE);
        }
        return decision;
    }
}
