package com.paylink.backend.features.refund.api;

import com.paylink.backend.features.refund.api.dto.RefundRequest;
import com.paylink.backend.features.refund.api.dto.RefundResponse;
import com.paylink.backend.features.refund.application.RefundService;
import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.refund.domain.RefundStatus;
import com.paylink.backend.shared.security.ActorIdentity;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RefundController {
    private final RefundService refunds;
    private final CustomerService customers;
    public RefundController(RefundService refunds, CustomerService customers) { this.refunds = refunds; this.customers = customers; }

    @PostMapping("/payments/{paymentId}/refund-requests")
    @PreAuthorize("@ownership.canAccessPayment(#paymentId, #request.customerId(), authentication)")
    public RefundResponse request(@PathVariable UUID paymentId, @Valid @RequestBody RefundRequest request) {
        return RefundResponse.from(refunds.request(paymentId, request.customerId(), request.reason()));
    }

    @GetMapping("/refunds")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public List<RefundResponse> list(@RequestParam(required = false) RefundStatus status) {
        return refunds.listRefunds(status).stream().map(RefundResponse::from).toList();
    }

    @GetMapping("/refunds/mine")
    @PreAuthorize("isAuthenticated()")
    public List<RefundResponse> mine(Authentication authentication) {
        UUID customerId = customers.getCustomerByPhone(authentication.getName()).getId();
        return refunds.listForCustomer(customerId).stream().map(RefundResponse::from).toList();
    }

    @GetMapping("/refunds/{refundId}")
    @PreAuthorize("@ownership.canAccessRefund(#refundId, authentication)")
    public RefundResponse get(@PathVariable UUID refundId) { return RefundResponse.from(refunds.getRefund(refundId)); }

    @PostMapping("/refunds/{refundId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public RefundResponse approve(@PathVariable UUID refundId, Authentication authentication) {
        return RefundResponse.from(refunds.approve(refundId, ActorIdentity.id(authentication), ActorIdentity.role(authentication)));
    }

    @PostMapping("/refunds/{refundId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public RefundResponse reject(@PathVariable UUID refundId,
                                 @RequestBody(required = false) RejectRefundRequest request,
                                 Authentication authentication) {
        String reason = request == null ? null : request.reason();
        return RefundResponse.from(refunds.reject(refundId, ActorIdentity.id(authentication), ActorIdentity.role(authentication), reason));
    }

    public record RejectRefundRequest(String reason) {}
}
