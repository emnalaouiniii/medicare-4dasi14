package tn.esprit.medicare.notification.service;

import org.springframework.stereotype.Service;
import tn.esprit.medicare.notification.document.Notification;
import tn.esprit.medicare.notification.document.NotificationTemplate;
import tn.esprit.medicare.notification.dto.NotificationRequest;
import tn.esprit.medicare.notification.dto.SendFromTemplateRequest;
import tn.esprit.medicare.notification.dto.TemplateRequest;
import tn.esprit.medicare.notification.enums.Channel;
import tn.esprit.medicare.notification.exception.ConflictException;
import tn.esprit.medicare.notification.exception.ResourceNotFoundException;
import tn.esprit.medicare.notification.repository.NotificationTemplateRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class NotificationTemplateService {

    private final NotificationTemplateRepository repository;
    private final NotificationService notificationService;

    public NotificationTemplateService(NotificationTemplateRepository repository, NotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
    }

    public NotificationTemplate create(TemplateRequest r) {
        if (repository.existsByCode(r.code())) {
            throw new ConflictException("Un modèle avec le code " + r.code() + " existe déjà");
        }
        NotificationTemplate t = new NotificationTemplate();
        apply(t, r);
        t.setCreatedAt(LocalDateTime.now());
        return repository.save(t);
    }

    public List<NotificationTemplate> getAll() {
        return repository.findAll();
    }

    public NotificationTemplate getById(String id) {
        return findOrThrow(id);
    }

    public NotificationTemplate update(String id, TemplateRequest r) {
        NotificationTemplate t = findOrThrow(id);
        if (!t.getCode().equals(r.code()) && repository.existsByCode(r.code())) {
            throw new ConflictException("Un modèle avec le code " + r.code() + " existe déjà");
        }
        apply(t, r);
        return repository.save(t);
    }

    public void delete(String id) {
        repository.delete(findOrThrow(id));
    }

    /** Crée une notification à partir du modèle "code" en remplaçant les {variables}. */
    public Notification send(String code, SendFromTemplateRequest r) {
        NotificationTemplate t = repository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Modèle introuvable avec le code " + code));
        Map<String, String> vars = r.variables() == null ? Map.of() : r.variables();
        return notificationService.send(new NotificationRequest(
                r.recipientId(), r.recipientEmail(), t.getType(), t.getChannel(),
                fill(t.getSubject(), vars), fill(t.getBody(), vars)));
    }

    private static String fill(String text, Map<String, String> vars) {
        String result = text;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            result = result.replace("{" + e.getKey() + "}", e.getValue());
        }
        return result;
    }

    private void apply(NotificationTemplate t, TemplateRequest r) {
        t.setCode(r.code());
        t.setType(r.type());
        t.setChannel(r.channel() == null ? Channel.IN_APP : r.channel());
        t.setSubject(r.subject());
        t.setBody(r.body());
    }

    private NotificationTemplate findOrThrow(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Modèle introuvable avec l'id " + id));
    }
}
