package com.paylink.backend.features.billinquiry.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record BillInquiryHistoryItem(UUID id, UUID serviceId, String serviceName, String billerName,
                                     String billReference, String accountReference, String customerName,
                                     BigDecimal amount, BigDecimal fee, BigDecimal totalAmount,
                                     Map<String, String> details, String requestedBy, Instant createdAt) {}
