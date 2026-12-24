package tn.esprit.medicare.notification.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.medicare.notification.document.Notification;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    List<Notification> findByRecipientIdOrderBySentAtDesc(String recipientId);

    List<Notification> findByRecipientIdAndReadFalseOrderBySentAtDesc(String recipientId);

    long countByRecipientIdAndReadFalse(String recipientId);
}
