package com.stockastic.portfolio.service.impl;

import com.stockastic.portfolio.audit.AuditEventRequest;
import com.stockastic.portfolio.audit.AuditEventService;
import com.stockastic.portfolio.dto.internal.PortfolioAccountWalletResult;
import com.stockastic.portfolio.entity.PortfolioAccountEntity;
import com.stockastic.portfolio.entity.WalletEntity;
import com.stockastic.portfolio.repository.PortfolioAccountJpaRepository;
import com.stockastic.portfolio.repository.WalletJpaRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Owns the transaction that creates an account-wallet pair.
 *
 * <p>The explicit flush makes a database uniqueness violation occur inside
 * this transaction. The transaction then rolls back before the caller
 * performs its authoritative duplicate read.</p>
 */
@Service
@Profile("database")
public class PortfolioAccountWalletCreateTransaction {

    private final PortfolioAccountJpaRepository accountRepository;
    private final WalletJpaRepository walletRepository;
    private final AuditEventService auditEventService;

    public PortfolioAccountWalletCreateTransaction(
            PortfolioAccountJpaRepository accountRepository,
            WalletJpaRepository walletRepository,
            AuditEventService auditEventService) {
        this.accountRepository = accountRepository;
        this.walletRepository = walletRepository;
        this.auditEventService = auditEventService;
    }

    @Transactional
    public PortfolioAccountWalletResult create(
            PortfolioAccountEntity account,
            WalletEntity wallet,
            AuditEventRequest auditRequest,
            UUID correlationId) {
        accountRepository.saveAndFlush(account);
        walletRepository.saveAndFlush(wallet);
        auditEventService.record(auditRequest);
        return new PortfolioAccountWalletResult(
                account, wallet, PortfolioAccountWalletResult.ResultType.CREATED, correlationId);
    }
}
