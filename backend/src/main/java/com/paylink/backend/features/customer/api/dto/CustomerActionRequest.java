package com.paylink.backend.features.customer.api.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record CustomerActionRequest(@NotBlank String reason, Instant blockedUntil) {}
