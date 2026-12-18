package com.paylink.backend.features.billinquiry.application;

import com.paylink.backend.features.billinquiry.infrastructure.persistence.BillInquiryEntity;
import com.paylink.backend.features.billinquiry.infrastructure.persistence.BillInquiryJpaRepository;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentJpaRepository;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillInquiryPaymentLinker {
    private final BillInquiryJpaRepository inquiries;
    private final PaymentJpaRepository payments;

    public BillInquiryPaymentLinker(BillInquiryJpaRepository inquiries, PaymentJpaRepository payments) {
        this.inquiries = inquiries; this.payments = payments;
    }

    @Transactional
    public void validate(UUID inquiryId, UUID serviceId, String accountReference, Map<String, String> fields,
                         BigDecimal amount, String idempotencyKey,
                         String username, String role) {
        BillInquiryEntity inquiry = findForUpdate(inquiryId);
        if (!inquiry.getServiceId().equals(serviceId)
            || !inquiry.getAccountReference().equals(accountReference.trim())
            || !inquiry.getAccountFields().equals(fields == null ? Map.of() : fields)
            || inquiry.getAmount().compareTo(amount) != 0)
            throw new IllegalArgumentException("Payment details do not match the selected bill inquiry");
        if (!role.equals("ADMIN") && !role.equals("SUPPORT") && !inquiry.getRequestedBy().equals(username))
            throw new IllegalArgumentException("This bill inquiry belongs to another account");
        if (inquiry.getPaymentId() != null) {
            boolean sameIntent = payments.findById(inquiry.getPaymentId())
                .map(payment -> payment.getIdempotencyKey().equals(idempotencyKey)).orElse(false);
            if (!sameIntent) throw new IllegalArgumentException("This bill inquiry has already been paid or submitted");
        }
        inquiry.reservePaymentAttempt(idempotencyKey);
        inquiries.save(inquiry);
    }

    @Transactional
    public void link(UUID inquiryId, UUID paymentId) {
        BillInquiryEntity inquiry = findForUpdate(inquiryId);
        inquiry.linkPayment(paymentId);
        inquiries.save(inquiry);
    }

    private BillInquiryEntity findForUpdate(UUID id) {
        if (id == null) throw new IllegalArgumentException("Bill inquiry ID is required");
        return inquiries.findByIdForUpdate(id)
            .orElseThrow(() -> new ResourceNotFoundException("Bill inquiry not found: " + id));
    }
}
