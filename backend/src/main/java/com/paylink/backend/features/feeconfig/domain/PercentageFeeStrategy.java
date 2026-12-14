package com.paylink.backend.features.feeconfig.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PercentageFeeStrategy implements FeeStrategy {
    private final BigDecimal rate;
    private final BigDecimal minimum;

    public PercentageFeeStrategy(BigDecimal rate, BigDecimal minimum) {
        this.rate = rate;
        this.minimum = minimum;
    }

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        BigDecimal percentageFee = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        return percentageFee.max(minimum).setScale(2, RoundingMode.HALF_UP);
    }
}
