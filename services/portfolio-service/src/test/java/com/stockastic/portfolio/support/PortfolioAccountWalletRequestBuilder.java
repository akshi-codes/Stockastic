package com.stockastic.portfolio.support;

import com.stockastic.portfolio.dto.request.PortfolioAccountWalletRequest;

import java.util.UUID;

public class PortfolioAccountWalletRequestBuilder {

    private UUID userId = PortfolioAccountWalletFixture.USER_ID;
    private String role = "INVESTOR";
    private String accountStatus = "ACTIVE";

    public PortfolioAccountWalletRequestBuilder userId(UUID value) {
        userId = value;
        return this;
    }

    public PortfolioAccountWalletRequestBuilder role(String value) {
        role = value;
        return this;
    }

    public PortfolioAccountWalletRequestBuilder accountStatus(String value) {
        accountStatus = value;
        return this;
    }

    public PortfolioAccountWalletRequest build() {
        return new PortfolioAccountWalletRequest(userId, role, accountStatus);
    }
}
