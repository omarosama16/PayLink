package com.paylink.backend.features.customer.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterAgentRequest(@NotBlank String name, @NotBlank String phone, @NotBlank String terminalId,
                                   @NotBlank @Size(min = 8, max = 100) String password) {}
