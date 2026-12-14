package com.paylink.backend.features.feeconfig.domain;

import java.math.BigDecimal;

public class TieredFeeStrategy implements FeeStrategy {
    private final BigDecimal threshold;
    private final BigDecimal lowFee;
    private final BigDecimal highFee;

    public TieredFeeStrategy(BigDecimal threshold, BigDecimal lowFee, BigDecimal highFee) {
        this.threshold = threshold;
        this.lowFee = lowFee;
        this.highFee = highFee;
    }

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        return amount.compareTo(threshold) <= 0 ? lowFee : highFee;
    }
}
