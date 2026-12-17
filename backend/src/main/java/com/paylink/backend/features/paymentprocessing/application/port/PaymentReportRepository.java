package com.paylink.backend.features.paymentprocessing.application.port;

import com.paylink.backend.features.paymentprocessing.application.DailyPaymentReport;
import java.time.LocalDate;

public interface PaymentReportRepository {
    DailyPaymentReport dailyTotals(LocalDate date);
}
