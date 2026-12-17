package com.paylink.backend.features.customer.api.dto;

import com.paylink.backend.features.customer.domain.VerificationLevel;
import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(UUID id, String name, String phone, VerificationLevel verificationLevel,
                               boolean blocked, Instant blockedUntil) {}
