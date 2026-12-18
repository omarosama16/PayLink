package com.paylink.backend.shared.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("rabbitmq")
public class RabbitEventConfiguration {
    public static final String EXCHANGE = "paylink.events";
    public static final String ROUTING_KEY = "payment.outcome";
    public static final String NOTIFICATIONS_QUEUE = "paylink.notifications";
    public static final String RECONCILIATION_QUEUE = "paylink.reconciliation";

    @Bean
    Declarables paylinkEventTopology() {
        TopicExchange exchange = new TopicExchange(EXCHANGE, true, false);
        Queue notifications = QueueBuilder.durable(NOTIFICATIONS_QUEUE).build();
        Queue reconciliation = QueueBuilder.durable(RECONCILIATION_QUEUE).build();
        Binding notificationBinding = BindingBuilder.bind(notifications).to(exchange).with(ROUTING_KEY);
        Binding reconciliationBinding = BindingBuilder.bind(reconciliation).to(exchange).with(ROUTING_KEY);
        return new Declarables(exchange, notifications, reconciliation, notificationBinding, reconciliationBinding);
    }
}
