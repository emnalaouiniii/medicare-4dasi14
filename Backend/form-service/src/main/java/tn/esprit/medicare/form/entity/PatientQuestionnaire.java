package tn.esprit.medicare.form.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Entité 1 : questionnaire rempli par le PATIENT avant la consultation (symptômes, traitements...). */
@Entity
@Table(name = "patient_questionnaires")
public class PatientQuestionnaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Référence vers user-service (rôle PATIENT). */
    @Column(nullable = false)
    private Long patientId;

    /** Médecin à qui le questionnaire est destiné (rôle DOCTOR). */
    @Column(nullable = false)
    private Long doctorId;

    /** Rendez-vous concerné (appointment-service), optionnel. */
    private Long appointmentId;

    @Column(nullable = false, length = 1000)
    private String symptoms;

    @Column(length = 100)
    private String symptomDuration;

    /** Douleur de 0 (aucune) à 10 (insupportable). */
    private Integer painLevel;

    @Column(length = 500)
    private String currentTreatments;

    @Column(length = 500)
    private String allergies;

    @Column(length = 1000)
    private String comments;

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    private LocalDateTime updatedAt;

    public PatientQuestionnaire() {
    }

    @PrePersist
    void onCreate() {
        submittedAt = LocalDateTime.now();
        updatedAt = submittedAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }

    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

    public String getSymptomDuration() { return symptomDuration; }
    public void setSymptomDuration(String symptomDuration) { this.symptomDuration = symptomDuration; }

    public Integer getPainLevel() { return painLevel; }
    public void setPainLevel(Integer painLevel) { this.painLevel = painLevel; }

    public String getCurrentTreatments() { return currentTreatments; }
    public void setCurrentTreatments(String currentTreatments) { this.currentTreatments = currentTreatments; }

    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
