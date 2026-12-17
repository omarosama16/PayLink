package com.paylink.backend.features.billercatalog.api.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record SaveBillerRequest(UUID id, @NotBlank String code, @NotBlank String name,
                                @NotBlank String protocol, boolean active, @NotBlank String reason) {}
