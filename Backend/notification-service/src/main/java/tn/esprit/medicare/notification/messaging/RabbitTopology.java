package tn.esprit.medicare.notification.messaging;

import org.springframework.amqp.core.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "medicare.messaging.enabled", havingValue = "true")
public class RabbitTopology {
    public static final String EXCHANGE = "medicare.events";
    public static final String KEY = "appointment.confirmed.v1";
    public static final String QUEUE = "notifications.appointment.confirmed.v1";

    public static final String PRESCRIPTION = "prescription.created.v1";
    public static final String PAYMENT = "payment.completed.v1";
    public static final String CERTIFICATE = "certificate.issued.v1";

    @Bean
    Declarables notificationBindings() {
        DirectExchange events = new DirectExchange(EXCHANGE);
        var declarations = new java.util.ArrayList<Declarable>();
        declarations.add(events);
        for (String key : java.util.List.of(KEY, PRESCRIPTION, PAYMENT, CERTIFICATE)) {
            String name = "notifications." + key;
            Queue failed = QueueBuilder.durable(name + ".failed").build();
            Queue inbox = QueueBuilder.durable(name).deadLetterExchange("")
                    .deadLetterRoutingKey(failed.getName()).build();
            declarations.add(failed);
            declarations.add(inbox);
            declarations.add(BindingBuilder.bind(inbox).to(events).with(key));
        }
        return new Declarables(declarations);
    }
}
