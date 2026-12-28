package tn.esprit.medicare.appointment.messaging;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import tn.esprit.medicare.appointment.entity.Appointment;

@Entity
@Table(name = "appointment_outbox")
public class BookingEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String eventId;
    private Long appointmentId;
    private Long patientId;
    private LocalDateTime scheduledAt;

    protected BookingEvent() {}

    public BookingEvent(Appointment appointment) {
        eventId = UUID.randomUUID().toString();
        appointmentId = appointment.getId();
        patientId = appointment.getPatientId();
        scheduledAt = appointment.getDateTime();
    }

    public String getEventId() { return eventId; }
    public Long getAppointmentId() { return appointmentId; }
    public Long getPatientId() { return patientId; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }
}
