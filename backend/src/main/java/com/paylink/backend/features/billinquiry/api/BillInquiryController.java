package com.paylink.backend.features.billinquiry.api;

import com.paylink.backend.features.billinquiry.api.dto.BillInquiryRequest;
import com.paylink.backend.features.billinquiry.api.dto.BillInquiryResponse;
import com.paylink.backend.features.billinquiry.application.BillInquiryService;
import com.paylink.backend.features.billinquiry.application.BillInquiryHistoryWriter;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bill-inquiries")
public class BillInquiryController {
    private final BillInquiryService inquiries;
    private final BillInquiryHistoryWriter history;
    public BillInquiryController(BillInquiryService inquiries, BillInquiryHistoryWriter history) {
        this.inquiries = inquiries; this.history = history;
    }

    @PostMapping
    public BillInquiryResponse inquire(@Valid @RequestBody BillInquiryRequest request, Authentication authentication) {
        var quote = inquiries.inquire(request.serviceId(), request.accountReference(), request.fields());
        var inquiryId = history.record(request, quote, authentication.getName());
        return new BillInquiryResponse(inquiryId, quote.billReference(), quote.customerName(), quote.amount(), quote.fee(),
            quote.totalAmount(), quote.details());
    }
}
