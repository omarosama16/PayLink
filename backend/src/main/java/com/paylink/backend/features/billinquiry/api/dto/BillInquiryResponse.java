package com.paylink.backend.features.billinquiry.api.dto;

import java.math.BigDecimal;
import java.util.Map;

public record BillInquiryResponse(String billReference, String customerName, BigDecimal amount,
                                  BigDecimal fee, BigDecimal totalAmount, Map<String, String> details) {}
