package com.paylink.backend.features.feeconfig.application;

import java.math.BigDecimal;

/** Read-only fee configuration contract used by Agent Commission. */
public interface CommissionRateProvider {
    BigDecimal getCommissionRate();
}
