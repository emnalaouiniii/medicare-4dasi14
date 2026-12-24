package tn.esprit.medicare.notification.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import tn.esprit.medicare.notification.enums.Channel;
import tn.esprit.medicare.notification.enums.NotificationType;

import java.time.LocalDateTime;

/**
 * Document 2 : modèle de notification réutilisable, collection "notification_templates".
 * Le sujet et le message peuvent contenir des variables {nom}, {date}... remplacées à l'envoi.
 */
@Document(collection = "notification_templates")
public class NotificationTemplate {

    @Id
    private String id;

    /** Code unique du modèle, ex. RDV_CONFIRME. */
    private String code;

    private NotificationType type;

    private Channel channel;

    private String subject;

    private String body;

    private LocalDateTime createdAt;

    public NotificationTemplate() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }

    public Channel getChannel() { return channel; }
    public void setChannel(Channel channel) { this.channel = channel; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
