package tn.esprit.medicare.prescription.messaging;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "prescription_outbox")
public class PrescriptionEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String eventId;
    @Column(nullable = false)
    private Long resourceId;
    @Column(nullable = false)
    private Long patientId;

    protected PrescriptionEvent() {}

    public PrescriptionEvent(Long resourceId, Long patientId) {
        this.eventId = UUID.randomUUID().toString();
        this.resourceId = resourceId;
        this.patientId = patientId;
    }

    public String getEventId() { return eventId; }
    public Long getResourceId() { return resourceId; }
    public Long getPatientId() { return patientId; }
}
