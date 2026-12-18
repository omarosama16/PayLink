package com.paylink.backend.shared.messaging;

import com.paylink.backend.features.notifications.application.PaymentOutcomeEvent;
import com.paylink.backend.features.paymentprocessing.application.PaymentOutcomeMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Component
@Profile("rabbitmq")
public class RabbitPaymentOutcomeBridge {
    private final RabbitTemplate rabbit;
    private final ObjectMapper objectMapper;

    public RabbitPaymentOutcomeBridge(RabbitTemplate rabbit, ObjectMapper objectMapper) {
        this.rabbit = rabbit;
        this.objectMapper = objectMapper;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(PaymentOutcomeEvent event) {
        var payment = event.payment();
        PaymentOutcomeMessage message = new PaymentOutcomeMessage(payment.getReference(),
            payment.getCurrentState().name(), payment.getOutcomeReason(), payment.getCreatedAt());
        rabbit.convertAndSend(RabbitEventConfiguration.EXCHANGE, RabbitEventConfiguration.ROUTING_KEY,
            objectMapper.writeValueAsString(message));
    }
}
