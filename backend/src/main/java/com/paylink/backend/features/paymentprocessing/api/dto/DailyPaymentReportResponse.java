package com.paylink.backend.features.paymentprocessing.api.dto;

import com.paylink.backend.features.paymentprocessing.application.DailyPaymentReport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record DailyPaymentReportResponse(LocalDate date, long paymentCount, BigDecimal feesEarned,
                                        BigDecimal commissionsPaid, Map<String, Long> failuresByBiller) {
    public static DailyPaymentReportResponse from(DailyPaymentReport report) {
        return new DailyPaymentReportResponse(report.date(), report.paymentCount(), report.feesEarned(),
            report.commissionsPaid(), report.failuresByBiller());
    }
}
