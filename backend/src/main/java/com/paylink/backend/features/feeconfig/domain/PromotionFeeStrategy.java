package com.paylink.backend.features.feeconfig.domain;

import java.math.BigDecimal;

public class PromotionFeeStrategy implements FeeStrategy {
    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        return BigDecimal.ZERO.setScale(2);
    }
}
