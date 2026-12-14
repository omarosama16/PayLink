package com.paylink.backend.features.feeconfig.domain;

import java.math.BigDecimal;

public class FixedFeeStrategy implements FeeStrategy {
    private final BigDecimal fixedFee;

    public FixedFeeStrategy(BigDecimal fixedFee) {
        this.fixedFee = fixedFee;
    }

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        return fixedFee;
    }
}
