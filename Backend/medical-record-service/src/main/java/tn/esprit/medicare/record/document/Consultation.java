package tn.esprit.medicare.record.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/** Document 2 : consultation ajoutée au dossier d'un patient, collection "consultations". */
@Document(collection = "consultations")
public class Consultation {

    @Id
    private String id;

    /** Dossier médical auquel appartient la consultation. */
    @Indexed
    private String recordId;

    private Long patientId;

    /** Médecin (user-service, rôle DOCTOR). */
    private Long doctorId;

    /** Rendez-vous concerné (appointment-service), optionnel. */
    private Long appointmentId;

    private LocalDateTime date;

    private String diagnosis;

    private String notes;

    public Consultation() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRecordId() { return recordId; }
    public void setRecordId(String recordId) { this.recordId = recordId; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
