package tn.esprit.medicare.user.entity;

import jakarta.persistence.*;
import tn.esprit.medicare.user.enums.SlotStatus;

import java.time.LocalDate;
import java.time.LocalTime;

/** Entité 2 : créneau de consultation d'un médecin (User de rôle DOCTOR). */
@Entity
@Table(name = "availabilities",
        uniqueConstraints = @UniqueConstraint(columnNames = {"doctor_id", "date", "start_time"}))
public class Availability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "doctor_id")
    private User doctor;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SlotStatus status = SlotStatus.FREE;

    /** Verrou optimiste : empêche deux réservations simultanées du même créneau. */
    @Version
    private Long version;

    public Availability() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getDoctor() { return doctor; }
    public void setDoctor(User doctor) { this.doctor = doctor; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public SlotStatus getStatus() { return status; }
    public void setStatus(SlotStatus status) { this.status = status; }

    public Long getVersion() { return version; }
}
