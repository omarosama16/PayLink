package com.paylink.backend.features.customer.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterCustomerRequest(@NotBlank String name, @NotBlank String phone,
                                      @NotBlank @Size(min = 8, max = 100) String password) {}
