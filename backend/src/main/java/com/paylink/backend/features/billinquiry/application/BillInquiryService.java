package com.paylink.backend.features.billinquiry.application;

import com.paylink.backend.features.billinquiry.domain.BillInquiryQuote;
import java.util.Map;
import java.util.UUID;

public interface BillInquiryService {
    /** TODO: Validate service/account fields, query its biller adapter, calculate fee and total, and return a quote. */
    BillInquiryQuote inquire(UUID serviceId, String accountReference, Map<String, String> fields);
}
