package com.paylink.backend.features.paymentprocessing.api;

import com.paylink.backend.features.paymentprocessing.application.CreatePaymentCommand;
import com.paylink.backend.features.paymentprocessing.application.PaymentApplicationService;
import com.paylink.backend.features.paymentprocessing.api.dto.CreatePaymentRequest;
import com.paylink.backend.features.paymentprocessing.api.dto.PaymentResponse;
import com.paylink.backend.features.paymentprocessing.api.mapper.PaymentResponseMapper;
import com.paylink.backend.features.paymentprocessing.application.PaymentService;
import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.billinquiry.application.BillInquiryPaymentLinker;
import com.paylink.backend.shared.security.ActorIdentity;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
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
    private final PaymentService payments;
    private final CustomerService customers;
    private final PaymentResponseMapper responses;
    private final BillInquiryPaymentLinker billInquiries;

    public PaymentController(PaymentApplicationService paymentService, PaymentService payments,
                             CustomerService customers, PaymentResponseMapper responses,
                             BillInquiryPaymentLinker billInquiries) {
        this.paymentService = paymentService;
        this.payments = payments;
        this.customers = customers;
        this.responses = responses;
        this.billInquiries = billInquiries;
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public List<PaymentResponse> myPayments(Authentication authentication) {
        String role = ActorIdentity.role(authentication);
        var result = role.equals("ADMIN") || role.equals("SUPPORT")
            ? payments.listRecent()
            : role.equals("AGENT")
                ? payments.listForAgent(customers.getCustomerByPhone(authentication.getName()).getId())
                : payments.listForCustomer(customers.getCustomerByPhone(authentication.getName()).getId());
        return result.stream().map(responses::toResponse).toList();
    }

    @PostMapping
    @PreAuthorize("@ownership.canCreatePayment(#request.customerId(), #request.agentTerminalId(), authentication)")
    public PaymentResponse createPayment(
        @Valid @RequestBody CreatePaymentRequest request,
        Authentication authentication
    ) {
        if (request.billInquiryId() != null) {
            billInquiries.validate(request.billInquiryId(), request.serviceId(), request.accountReference(),
                request.fields(), request.amount(), request.idempotencyKey(), authentication.getName(), ActorIdentity.role(authentication));
        }
        PaymentResponse response = responses.toResponse(paymentService.createPayment(new CreatePaymentCommand(
            request.customerId(),
            request.serviceId(),
            request.amount(),
            request.idempotencyKey(),
            request.accountReference(),
            request.fields(),
            request.agentTerminalId()
        )));
        if (request.billInquiryId() != null) billInquiries.link(request.billInquiryId(), response.id());
        return response;
    }

    @GetMapping("/{reference}")
    @PreAuthorize("@ownership.canAccessPayment(#reference, authentication)")
    public PaymentResponse getPayment(@PathVariable String reference) {
        return responses.toResponse(paymentService.getPayment(reference));
    }
}
