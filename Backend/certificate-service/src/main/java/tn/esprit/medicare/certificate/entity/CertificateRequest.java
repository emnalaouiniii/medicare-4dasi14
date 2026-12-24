package tn.esprit.medicare.certificate.entity;

import jakarta.persistence.*;
import tn.esprit.medicare.certificate.enums.CertificateType;
import tn.esprit.medicare.certificate.enums.RequestStatus;

import java.time.LocalDateTime;

/** Entité 1 : demande de certificat envoyée par le PATIENT à un médecin. */
@Entity
@Table(name = "certificate_requests")
public class CertificateRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Référence vers user-service (rôle PATIENT). */
    @Column(nullable = false)
    private Long patientId;

    /** Médecin qui doit délivrer le certificat (rôle DOCTOR). */
    @Column(nullable = false)
    private Long doctorId;

    /** Rendez-vous concerné (appointment-service), optionnel. */
    private Long appointmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CertificateType type;

    /** Motif de la demande (ex. "justificatif pour mon employeur"). */
    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status = RequestStatus.PENDING;

    /** Réponse du médecin (surtout en cas de refus). */
    @Column(length = 500)
    private String doctorComment;

    @Column(nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    private LocalDateTime processedAt;

    public CertificateRequest() {
    }

    @PrePersist
    void onCreate() {
        requestedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }

    public CertificateType getType() { return type; }
    public void setType(CertificateType type) { this.type = type; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }

    public String getDoctorComment() { return doctorComment; }
    public void setDoctorComment(String doctorComment) { this.doctorComment = doctorComment; }

    public LocalDateTime getRequestedAt() { return requestedAt; }

    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
}
