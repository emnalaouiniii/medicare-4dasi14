package tn.esprit.medicare.prescription.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.concurrent.TimeUnit;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "medicare.messaging.enabled", havingValue = "true")
public class PrescriptionPublisher {
    private final EntityManager em;
    private final RabbitTemplate rabbit;
    private final ObjectMapper json;

    public PrescriptionPublisher(EntityManager em, RabbitTemplate rabbit, ObjectMapper json) {
        this.em = em;
        this.rabbit = rabbit;
        this.json = json;
    }

    // Chaque instance reserve une ligne. On la supprime uniquement apres confirmation du routage.
    @Scheduled(fixedDelayString = "${medicare.messaging.poll-ms:1500}")
    @Transactional(rollbackFor = Exception.class)
    public void publishNext() throws Exception {
        var rows = em.createQuery("select e from PrescriptionEvent e order by e.id", PrescriptionEvent.class)
                .setMaxResults(1).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint("jakarta.persistence.lock.timeout", -2).getResultList();
        if (rows.isEmpty()) return;
        var event = rows.get(0);
        var message = MessageBuilder.withBody(json.writeValueAsBytes(event))
                .setContentType("application/json").setMessageId(event.getEventId())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT).build();
        var receipt = new CorrelationData(event.getEventId());
        rabbit.send(RabbitTopology.EXCHANGE, RabbitTopology.KEY, message, receipt);
        var confirm = receipt.getFuture().get(5, TimeUnit.SECONDS);
        if (!confirm.isAck() || receipt.getReturned() != null) {
            throw new IllegalStateException("Evenement non achemine, nouvel essai au prochain cycle");
        }
        em.remove(event);
    }
}
