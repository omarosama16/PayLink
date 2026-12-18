package com.paylink.backend.features.wallet.api.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TopUpRequestTests {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void defaultsOmittedMethodToSimulatedCard() {
        TopUpRequest request = new TopUpRequest(new BigDecimal("25.00"), "customer-topup-1", null);

        assertEquals("CARD", request.method());
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsUnsupportedFundingMethods() {
        TopUpRequest request = new TopUpRequest(new BigDecimal("25.00"), "customer-topup-2", "CHEQUE");

        assertTrue(validator.validate(request).stream().anyMatch(error -> error.getPropertyPath().toString().equals("method")));
    }

    @Test
    void rejectsZeroOrNegativeAmountsAndBlankReferences() {
        TopUpRequest zero = new TopUpRequest(BigDecimal.ZERO, "zero-amount", "CARD");
        TopUpRequest negative = new TopUpRequest(new BigDecimal("-1.00"), "negative-amount", "CARD");
        TopUpRequest blankReference = new TopUpRequest(new BigDecimal("1.00"), " ", "CARD");

        assertTrue(validator.validate(zero).stream().anyMatch(error -> error.getPropertyPath().toString().equals("amount")));
        assertTrue(validator.validate(negative).stream().anyMatch(error -> error.getPropertyPath().toString().equals("amount")));
        assertTrue(validator.validate(blankReference).stream().anyMatch(error -> error.getPropertyPath().toString().equals("reference")));
    }
}
