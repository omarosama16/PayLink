package com.paylink.backend.features.paymentprocessing.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record DailyPaymentReport(
    LocalDate date,
    long paymentCount,
    BigDecimal feesEarned,
    BigDecimal commissionsPaid,
    Map<String, Long> failuresByBiller
) {
    public DailyPaymentReport {
        failuresByBiller = Map.copyOf(failuresByBiller);
    }
}
