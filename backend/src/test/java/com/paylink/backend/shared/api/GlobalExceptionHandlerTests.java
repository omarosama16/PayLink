package com.paylink.backend.shared.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.paylink.backend.shared.exception.FeatureNotImplementedException;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTests {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsMissingResourcesToNotFound() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/payments/missing");

        var response = handler.handleNotFound(
            new ResourceNotFoundException("Payment was not found"),
            request
        );

        assertEquals(404, response.getStatusCode().value());
        assertEquals("NOT_FOUND", response.getBody().error());
    }

    @Test
    void mapsScaffoldedOperationsToNotImplemented() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/payments");

        var response = handler.handleNotImplemented(
            new FeatureNotImplementedException("Payment creation"),
            request
        );

        assertEquals(501, response.getStatusCode().value());
        assertEquals("NOT_IMPLEMENTED", response.getBody().error());
    }
}
