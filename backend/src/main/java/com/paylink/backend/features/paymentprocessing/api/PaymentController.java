package com.paylink.backend.features.paymentprocessing.api;

import com.paylink.backend.features.paymentprocessing.application.PaymentService;
import com.paylink.backend.features.paymentprocessing.application.CreatePaymentCommand;
import com.paylink.backend.features.paymentprocessing.api.dto.CreatePaymentRequest;
import com.paylink.backend.features.paymentprocessing.api.dto.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public PaymentResponse createPayment(
        @Valid @RequestBody CreatePaymentRequest request
    ) {
        return PaymentResponse.from(paymentService.createPayment(new CreatePaymentCommand(
            request.customerId(),
            request.serviceId(),
            request.amount(),
            request.idempotencyKey()
        )));
    }

    @GetMapping("/{reference}")
    public PaymentResponse getPayment(@PathVariable String reference) {
        return PaymentResponse.from(paymentService.getPayment(reference));
    }
}
