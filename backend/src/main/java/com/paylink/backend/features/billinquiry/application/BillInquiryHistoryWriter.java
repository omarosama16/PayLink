package com.paylink.backend.features.billinquiry.application;

import com.paylink.backend.features.billinquiry.api.dto.BillInquiryRequest;
import com.paylink.backend.features.billinquiry.domain.BillInquiryQuote;
import com.paylink.backend.features.billinquiry.infrastructure.persistence.BillInquiryEntity;
import com.paylink.backend.features.billinquiry.infrastructure.persistence.BillInquiryJpaRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class BillInquiryHistoryWriter {
    private final BillInquiryJpaRepository inquiries;

    public BillInquiryHistoryWriter(BillInquiryJpaRepository inquiries) { this.inquiries = inquiries; }

    public UUID record(BillInquiryRequest request, BillInquiryQuote quote, String requestedBy) {
        UUID id = UUID.randomUUID();
        inquiries.save(new BillInquiryEntity(id, request.serviceId(), quote.billReference(),
            request.accountReference().trim(), request.fields(), quote.customerName(), quote.amount(), quote.fee(),
            quote.totalAmount(), quote.details(), requestedBy, Instant.now()));
        return id;
    }
}
