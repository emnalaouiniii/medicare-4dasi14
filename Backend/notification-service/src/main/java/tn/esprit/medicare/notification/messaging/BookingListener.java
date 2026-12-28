package tn.esprit.medicare.notification.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import tn.esprit.medicare.notification.document.Notification;
import tn.esprit.medicare.notification.enums.Channel;
import tn.esprit.medicare.notification.enums.NotificationType;
import tn.esprit.medicare.notification.repository.NotificationRepository;

@Component
@ConditionalOnProperty(name = "medicare.messaging.enabled", havingValue = "true")
public class BookingListener {
    record Confirmation(UUID eventId, long appointmentId, long patientId, LocalDateTime scheduledAt) {}
    private final NotificationRepository repository;
    private final ObjectMapper json;

    public BookingListener(NotificationRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @RabbitListener(queues = RabbitTopology.QUEUE)
    public void receive(Message message) throws IOException {
        var event = json.readValue(message.getBody(), Confirmation.class);
        if (event == null || event.eventId() == null || event.appointmentId() <= 0
                || event.patientId() <= 0 || event.scheduledAt() == null) {
            throw new IllegalArgumentException("Confirmation incomplete");
        }
        Notification n = new Notification();
        n.setId("booking-" + event.eventId());
        n.setRecipientId(Long.toString(event.patientId()));
        n.setChannel(Channel.IN_APP);
        n.setType(NotificationType.APPOINTMENT_CONFIRMED);
        n.setSubject("Rendez-vous confirmé");
        n.setMessage("Votre rendez-vous n°" + event.appointmentId() + " du "
                + event.scheduledAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm"))
                + " est confirmé.");
        n.setSentAt(LocalDateTime.now());
        n.setRead(false);
        try {
            repository.insert(n);
        } catch (DuplicateKeyException duplicate) {
            // Une nouvelle livraison ne doit pas remettre une notification lue a l'etat non lu.
            if (!repository.existsById(n.getId())) throw duplicate;
        }
    }
}
