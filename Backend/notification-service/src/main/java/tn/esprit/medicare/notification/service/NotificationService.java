package tn.esprit.medicare.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.medicare.notification.document.Notification;
import tn.esprit.medicare.notification.dto.NotificationRequest;
import tn.esprit.medicare.notification.enums.Channel;
import tn.esprit.medicare.notification.exception.ResourceNotFoundException;
import tn.esprit.medicare.notification.repository.NotificationRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service commun. Pour l'instant les notifications sont créées par l'API REST ;
 * prochaine étape : des listeners Kafka (appointment.*, prescription.created, payment.completed)
 * appelleront send() et un EmailSender enverra le mail.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public Notification send(NotificationRequest r) {
        Notification n = new Notification();
        n.setRecipientId(r.recipientId());
        n.setRecipientEmail(r.recipientEmail());
        n.setType(r.type());
        n.setChannel(r.channel() == null ? Channel.IN_APP : r.channel());
        n.setSubject(r.subject());
        n.setMessage(r.message());
        n.setSentAt(LocalDateTime.now());
        n.setRead(false);
        if (n.getChannel() == Channel.EMAIL) {
            // Simulation de l'envoi : à remplacer par JavaMailSender
            log.info("[EMAIL simulé] à {} : {}", r.recipientEmail(), r.subject());
        }
        return repository.save(n);
    }

    public List<Notification> getAll(String recipientId, boolean onlyUnread) {
        if (recipientId == null || recipientId.isBlank()) {
            return repository.findAll();
        }
        return onlyUnread
                ? repository.findByRecipientIdAndReadFalseOrderBySentAtDesc(recipientId)
                : repository.findByRecipientIdOrderBySentAtDesc(recipientId);
    }

    public Notification getById(String id) {
        return findOrThrow(id);
    }

    public long countUnread(String recipientId) {
        return repository.countByRecipientIdAndReadFalse(recipientId);
    }

    public Notification update(String id, NotificationRequest r) {
        Notification n = findOrThrow(id);
        n.setRecipientId(r.recipientId());
        n.setRecipientEmail(r.recipientEmail());
        n.setType(r.type());
        if (r.channel() != null) {
            n.setChannel(r.channel());
        }
        n.setSubject(r.subject());
        n.setMessage(r.message());
        return repository.save(n);
    }

    public Notification markAsRead(String id) {
        Notification n = findOrThrow(id);
        n.setRead(true);
        return repository.save(n);
    }

    public void delete(String id) {
        repository.delete(findOrThrow(id));
    }

    private Notification findOrThrow(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable avec l'id " + id));
    }
}
