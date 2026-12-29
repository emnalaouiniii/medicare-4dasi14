package tn.esprit.medicare.certificate.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import tn.esprit.medicare.certificate.enums.CertificateType;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Entité 2 : certificat délivré par le MÉDECIN en réponse à une demande (imprimable). */
@Entity
@Table(name = "certificates")
public class Certificate {
    @Transient
    private boolean notificationQueued;
    public boolean isNotificationQueued() { return notificationQueued; }
    public void setNotificationQueued(boolean queued) { notificationQueued = queued; }


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numéro affiché sur le certificat, ex. CERT-2026-00001. */
    @Column(unique = true, length = 30)
    private String number;

    /** Demande à l'origine du certificat (une demande -> un certificat). */
    @JsonIgnore
    @OneToOne(optional = false)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    private CertificateRequest request;

    @Column(nullable = false)
    private Long patientId;

    @Column(nullable = false)
    private Long doctorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CertificateType type;

    /** Texte du certificat rédigé par le médecin. */
    @Column(nullable = false, length = 2000)
    private String content;

    /** Jours de repos (arrêt de travail), 0 sinon. */
    private Integer restDays;

    private LocalDate startDate;

    private LocalDate endDate;

    @Column(nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    public Certificate() {
    }

    @PrePersist
    void onCreate() {
        issuedAt = LocalDateTime.now();
    }

    /** Id de la demande, affiché dans le JSON. */
    public Long getRequestId() { return request == null ? null : request.getId(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }

    public CertificateRequest getRequest() { return request; }
    public void setRequest(CertificateRequest request) { this.request = request; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public CertificateType getType() { return type; }
    public void setType(CertificateType type) { this.type = type; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Integer getRestDays() { return restDays; }
    public void setRestDays(Integer restDays) { this.restDays = restDays; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
}
