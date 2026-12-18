package com.paylink.backend.features.reconciliation.application;

import com.paylink.backend.features.paymentprocessing.application.PaymentOutcomeMessage;
import com.paylink.backend.shared.messaging.RabbitEventConfiguration;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@Profile("rabbitmq")
public class RabbitReconciliationEventListener {
    private final ObjectMapper objectMapper;
    private final ReconciliationOutcomeRecorder outcomes;

    public RabbitReconciliationEventListener(ObjectMapper objectMapper, ReconciliationOutcomeRecorder outcomes) {
        this.objectMapper = objectMapper;
        this.outcomes = outcomes;
    }

    @RabbitListener(queues = RabbitEventConfiguration.RECONCILIATION_QUEUE)
    public void onPaymentOutcome(String payload) {
        outcomes.record(objectMapper.readValue(payload, PaymentOutcomeMessage.class));
    }
}
