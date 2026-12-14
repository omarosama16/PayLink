package com.paylink.backend.features.feeconfig.application;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.feeconfig.domain.FeeStrategy;
import java.math.BigDecimal;

public class FeeCalculator {
    private final FeeAndLimitConfig config;

    public FeeCalculator(FeeAndLimitConfig config) {
        this.config = config;
    }

    /** TODO: Select active promotion, fixed, percentage, or tiered strategy from current configuration. */
    public FeeStrategy selectStrategy(Biller biller, BillerService service) {
        throw new UnsupportedOperationException("Fee strategy selection skeleton");
    }

    /** TODO: Calculate and round the fee according to the active business rule. */
    public BigDecimal calculateFee(BigDecimal amount, Biller biller, BillerService service) {
        return selectStrategy(biller, service).calculateFee(amount);
    }
}
