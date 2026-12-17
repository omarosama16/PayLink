package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.paymentprocessing.application.port.PaymentReportRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentReportService {
    private final PaymentReportRepository reports;

    public PaymentReportService(PaymentReportRepository reports) {
        this.reports = reports;
    }

    @Transactional(readOnly = true)
    public DailyPaymentReport dailyTotals(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Report date is required");
        return reports.dailyTotals(date);
    }
}
