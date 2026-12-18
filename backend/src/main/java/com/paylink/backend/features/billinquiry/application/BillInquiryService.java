package com.paylink.backend.features.billinquiry.application;

import com.paylink.backend.features.billinquiry.domain.BillInquiryQuote;
import java.util.Map;
import java.util.UUID;

public interface BillInquiryService {
    /** Validate the request, query the biller, and return a quote including fee and total. */
    BillInquiryQuote inquire(UUID serviceId, String accountReference, Map<String, String> fields);
}
