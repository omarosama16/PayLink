package com.paylink.backend.features.billinquiry.domain;

import java.math.BigDecimal;
import java.util.Map;

public record BillInquiryResult(
    String billReference,
    String customerName,
    BigDecimal amount,
    Map<String, String> details
) {}
