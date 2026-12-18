package com.paylink.backend.features.notifications.application;

import com.paylink.backend.features.paymentprocessing.application.PaymentOutcomeMessage;
import com.paylink.backend.features.paymentprocessing.application.PaymentService;
import com.paylink.backend.shared.messaging.RabbitEventConfiguration;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@Profile("rabbitmq")
public class RabbitNotificationEventListener {
    private final ObjectMapper objectMapper;
    private final PaymentService payments;
    private final NotificationService notifications;

    public RabbitNotificationEventListener(ObjectMapper objectMapper, PaymentService payments,
                                           NotificationService notifications) {
        this.objectMapper = objectMapper;
        this.payments = payments;
        this.notifications = notifications;
    }

    @RabbitListener(queues = RabbitEventConfiguration.NOTIFICATIONS_QUEUE)
    public void onPaymentOutcome(String payload) {
        PaymentOutcomeMessage message = objectMapper.readValue(payload, PaymentOutcomeMessage.class);
        var payment = payments.getPayment(message.paymentReference());
        if ("Completed".equals(message.paymentState())) notifications.notifyPaymentCompleted(payment);
        else notifications.notifyPaymentFailed(payment);
    }
}
