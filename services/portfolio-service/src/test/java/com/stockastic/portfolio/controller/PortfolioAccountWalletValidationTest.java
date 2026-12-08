package com.stockastic.portfolio.controller;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.portfolio.dto.request.PortfolioAccountWalletRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PortfolioAccountWalletValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final ObjectMapper objectMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);

    @Test
    void rejectsMissingOrIneligibleIdentityContext() {
        PortfolioAccountWalletRequest request = new PortfolioAccountWalletRequest(
                null, "ADMIN", "INACTIVE");

        assertThat(validator.validate(request)).hasSize(3);
    }

    @Test
    void rejectsUnknownAndClientOwnedFinancialFields() {
        String body = "{\"userId\":\"" + UUID.randomUUID()
                + "\",\"role\":\"INVESTOR\",\"accountStatus\":\"ACTIVE\","
                + "\"currency\":\"USD\",\"availableBalance\":100}";

        assertThatThrownBy(() -> objectMapper.readValue(body, PortfolioAccountWalletRequest.class))
                .isInstanceOf(Exception.class);
    }
}
