package com.paylink.backend.features.billinquiry.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import java.util.UUID;

public record BillInquiryRequest(@NotNull UUID serviceId, @NotBlank String accountReference,
                                 Map<String, String> fields) {}
