package com.paylink.backend.features.billinquiry.api;

import com.paylink.backend.features.billinquiry.api.dto.BillInquiryRequest;
import com.paylink.backend.features.billinquiry.api.dto.BillInquiryResponse;
import com.paylink.backend.features.billinquiry.application.BillInquiryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bill-inquiries")
public class BillInquiryController {
    private final BillInquiryService inquiries;
    public BillInquiryController(BillInquiryService inquiries) { this.inquiries = inquiries; }

    @PostMapping
    public BillInquiryResponse inquire(@Valid @RequestBody BillInquiryRequest request) {
        var quote = inquiries.inquire(request.serviceId(), request.accountReference(), request.fields());
        return new BillInquiryResponse(quote.billReference(), quote.customerName(), quote.amount(), quote.fee(),
            quote.totalAmount(), quote.details());
    }
}
