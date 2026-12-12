package com.paylink.backend.features.feeconfig.domain;

import java.math.BigDecimal;

public interface FeeStrategy {
    BigDecimal calculateFee(BigDecimal amount);
}
