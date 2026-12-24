package tn.esprit.medicare.notification.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import tn.esprit.medicare.notification.enums.Channel;
import tn.esprit.medicare.notification.enums.NotificationType;

import java.time.LocalDateTime;

/** Document 1 : notification envoyée à un patient ou un médecin, collection "notifications". */
@Document(collection = "notifications")
public class Notification {

    @Id
    private String id;

    /** Destinataire : id du patient ou du médecin. */
    @Indexed
    private String recipientId;

    private String recipientEmail;

    private NotificationType type;

    private Channel channel;

    private String subject;

    private String message;

    private LocalDateTime sentAt;

    private boolean read;

    public Notification() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRecipientId() { return recipientId; }
    public void setRecipientId(String recipientId) { this.recipientId = recipientId; }

    public String getRecipientEmail() { return recipientEmail; }
    public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }

    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }

    public Channel getChannel() { return channel; }
    public void setChannel(Channel channel) { this.channel = channel; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}
