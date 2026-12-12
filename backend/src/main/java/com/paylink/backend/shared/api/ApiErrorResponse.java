package com.paylink.backend.shared.api;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
    Instant timestamp,
    int status,
    String error,
    String message,
    String path,
    Map<String, String> validationErrors
) {
    public ApiErrorResponse {
        validationErrors = Map.copyOf(validationErrors);
    }
}
