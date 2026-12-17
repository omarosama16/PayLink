package com.paylink.backend.features.billerintegration.application;

import com.paylink.backend.features.paymentprocessing.application.port.ReconciliationPaymentRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Service;

@Service
public class NetCoBatchService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Cairo");
    private final ReconciliationPaymentRepository payments;

    public NetCoBatchService(ReconciliationPaymentRepository payments) {
        this.payments = payments;
    }

    public String exportCsv(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Batch date is required");
        var start = date.atStartOfDay(BUSINESS_ZONE).toInstant();
        var end = date.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        StringBuilder csv = new StringBuilder("paymentReference,accountReference,amount\n");
        payments.findUnknownForSettlement("NETCO", start, end).forEach(payment -> csv
            .append(escape(payment.reference())).append(',')
            .append(escape(payment.accountReference())).append(',')
            .append(payment.amount().toPlainString()).append('\n'));
        return csv.toString();
    }

    private String escape(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
