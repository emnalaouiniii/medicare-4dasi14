package tn.esprit.medicare.appointment.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import tn.esprit.medicare.appointment.enums.AppointmentStatus;

import java.time.LocalDateTime;

/** Entité 2 : historique des changements de statut d'un rendez-vous (traçabilité). */
@Entity
@Table(name = "appointment_history")
public class AppointmentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    /** Statut avant le changement (null à la création). */
    @Enumerated(EnumType.STRING)
    @Column(length = 15)
    private AppointmentStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private AppointmentStatus newStatus;

    @Column(length = 255)
    private String comment;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    public AppointmentHistory() {
    }

    public AppointmentHistory(Appointment appointment, AppointmentStatus oldStatus,
                              AppointmentStatus newStatus, String comment) {
        this.appointment = appointment;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.comment = comment;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }

    public Appointment getAppointment() { return appointment; }

    /** Renvoyé dans le JSON à la place de l'objet Appointment complet. */
    public Long getAppointmentId() { return appointment != null ? appointment.getId() : null; }

    public AppointmentStatus getOldStatus() { return oldStatus; }

    public AppointmentStatus getNewStatus() { return newStatus; }

    public String getComment() { return comment; }

    public LocalDateTime getChangedAt() { return changedAt; }
}
