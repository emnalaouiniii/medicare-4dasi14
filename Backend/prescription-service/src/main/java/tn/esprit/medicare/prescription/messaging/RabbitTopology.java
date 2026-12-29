package tn.esprit.medicare.prescription.messaging;

import org.springframework.amqp.core.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "medicare.messaging.enabled", havingValue = "true")
public class RabbitTopology {
    public static final String EXCHANGE = "medicare.events";
    public static final String KEY = "prescription.created.v1";
    public static final String QUEUE = "notifications.prescription.created.v1";

    @Bean
    Declarables prescriptionBindings() {
        DirectExchange events = new DirectExchange(EXCHANGE);
        Queue failed = QueueBuilder.durable(QUEUE + ".failed").build();
        Queue inbox = QueueBuilder.durable(QUEUE).deadLetterExchange("")
                .deadLetterRoutingKey(failed.getName()).build();
        return new Declarables(events, failed, inbox, BindingBuilder.bind(inbox).to(events).with(KEY));
    }
}
