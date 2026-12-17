package com.paylink.backend.features.refund.api;

import com.paylink.backend.features.refund.api.dto.RefundRequest;
import com.paylink.backend.features.refund.api.dto.RefundResponse;
import com.paylink.backend.features.refund.application.RefundService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import com.paylink.backend.shared.security.ActorIdentity;

@RestController
@RequestMapping("/api")
public class RefundController {
    private final RefundService refunds;
    public RefundController(RefundService refunds) { this.refunds = refunds; }

    @PostMapping("/payments/{paymentId}/refund-requests")
    @PreAuthorize("@ownership.canAccessPayment(#paymentId, #request.customerId(), authentication)")
    public RefundResponse request(@PathVariable UUID paymentId, @Valid @RequestBody RefundRequest request) {
        return RefundResponse.from(refunds.request(paymentId, request.customerId(), request.reason()));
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
    public RefundResponse reject(@PathVariable UUID refundId, Authentication authentication) {
        return RefundResponse.from(refunds.reject(refundId, ActorIdentity.id(authentication), ActorIdentity.role(authentication)));
    }
}
