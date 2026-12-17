package com.paylink.backend.features.notifications.infrastructure;

import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.notifications.application.NotificationRecipientResolver;
import com.paylink.backend.features.notifications.domain.NotificationRecipient;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentJpaRepository;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Component;

@Component
public class JpaNotificationRecipientResolver implements NotificationRecipientResolver {
    private final PaymentJpaRepository payments;
    private final CustomerService customers;

    public JpaNotificationRecipientResolver(PaymentJpaRepository payments, CustomerService customers) {
        this.payments = payments; this.customers = customers;
    }

    @Override
    public NotificationRecipient resolve(Payment payment) {
        if (payment == null || payment.getId() == null) throw new IllegalArgumentException("Payment is required");
        var row = payments.findById(payment.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + payment.getReference()));
        var customer = customers.getCustomer(row.getCustomerId());
        return new NotificationRecipient(customer.getId(), customer.getPhone(), null, "paylink:" + customer.getId());
    }
}
