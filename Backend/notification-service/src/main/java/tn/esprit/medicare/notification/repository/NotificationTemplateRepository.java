package tn.esprit.medicare.notification.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.medicare.notification.document.NotificationTemplate;

import java.util.Optional;

public interface NotificationTemplateRepository extends MongoRepository<NotificationTemplate, String> {

    Optional<NotificationTemplate> findByCode(String code);

    boolean existsByCode(String code);
}
