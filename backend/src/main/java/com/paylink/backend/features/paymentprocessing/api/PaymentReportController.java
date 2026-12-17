package com.paylink.backend.features.paymentprocessing.api;

import com.paylink.backend.features.paymentprocessing.api.dto.DailyPaymentReportResponse;
import com.paylink.backend.features.paymentprocessing.application.PaymentReportService;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/admin/reports")
public class PaymentReportController {
    private final PaymentReportService reports;
    public PaymentReportController(PaymentReportService reports) { this.reports = reports; }

    @GetMapping("/daily")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public DailyPaymentReportResponse daily(@RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate reportDate = date == null ? LocalDate.now(ZoneId.of("Africa/Cairo")) : date;
        return DailyPaymentReportResponse.from(reports.dailyTotals(reportDate));
    }
}
