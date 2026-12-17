package com.paylink.backend.features.paymentprocessing.api;

import com.paylink.backend.features.paymentprocessing.application.CreatePaymentCommand;
import com.paylink.backend.features.paymentprocessing.application.PaymentApplicationService;
import com.paylink.backend.features.paymentprocessing.api.dto.CreatePaymentRequest;
import com.paylink.backend.features.paymentprocessing.api.dto.PaymentResponse;
import com.paylink.backend.features.paymentprocessing.api.mapper.PaymentResponseMapper;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentApplicationService paymentService;
    private final PaymentResponseMapper responses;

    public PaymentController(PaymentApplicationService paymentService, PaymentResponseMapper responses) {
        this.paymentService = paymentService;
        this.responses = responses;
    }

    @PostMapping
    @PreAuthorize("@ownership.canCreatePayment(#request.customerId(), #request.agentTerminalId(), authentication)")
    public PaymentResponse createPayment(
        @Valid @RequestBody CreatePaymentRequest request
    ) {
        return responses.toResponse(paymentService.createPayment(new CreatePaymentCommand(
            request.customerId(),
            request.serviceId(),
            request.amount(),
            request.idempotencyKey(),
            request.accountReference(),
            request.fields(),
            request.agentTerminalId()
        )));
    }

    @GetMapping("/{reference}")
    @PreAuthorize("@ownership.canAccessPayment(#reference, authentication)")
    public PaymentResponse getPayment(@PathVariable String reference) {
        return responses.toResponse(paymentService.getPayment(reference));
    }
}
