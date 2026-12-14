package com.paylink.backend.features.billinquiry.domain;

import java.math.BigDecimal;
import java.util.Map;

public record BillInquiryQuote(
    String billReference,
    String customerName,
    BigDecimal amount,
    BigDecimal fee,
    BigDecimal totalAmount,
    Map<String, String> details
) {}
