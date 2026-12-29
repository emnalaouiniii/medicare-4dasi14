package tn.esprit.medicare.certificate.messaging;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "certificate_outbox")
public class CertificateEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String eventId;
    @Column(nullable = false)
    private Long resourceId;
    @Column(nullable = false)
    private Long patientId;

    protected CertificateEvent() {}

    public CertificateEvent(Long resourceId, Long patientId) {
        this.eventId = UUID.randomUUID().toString();
        this.resourceId = resourceId;
        this.patientId = patientId;
    }

    public String getEventId() { return eventId; }
    public Long getResourceId() { return resourceId; }
    public Long getPatientId() { return patientId; }
}
