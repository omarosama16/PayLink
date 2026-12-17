package com.paylink.backend.features.billerintegration.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;

public record TopUpNetCallbackRequest(@NotBlank String paymentReference, @NotNull PaymentState state,
                                      @NotNull Instant occurredAt, String message) {}
