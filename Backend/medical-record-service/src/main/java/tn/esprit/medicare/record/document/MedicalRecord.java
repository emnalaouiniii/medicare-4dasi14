package tn.esprit.medicare.record.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Document 1 : dossier médical d'un patient (un seul dossier par patient), collection "medical_records". */
@Document(collection = "medical_records")
public class MedicalRecord {

    @Id
    private String id;

    /** Référence vers user-service (rôle PATIENT). */
    @Indexed(unique = true)
    private Long patientId;

    private String bloodPressure;

    private List<String> antecedents = new ArrayList<>();

    private List<String> allergies = new ArrayList<>();

    /** Résultats d'imagerie (scanner, IRM...) : sous-documents embarqués, fichiers dans GridFS. */
    private List<MedicalImage> images = new ArrayList<>();

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public MedicalRecord() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public String getBloodPressure() { return bloodPressure; }
    public void setBloodPressure(String bloodPressure) { this.bloodPressure = bloodPressure; }

    public List<String> getAntecedents() { return antecedents; }
    public void setAntecedents(List<String> antecedents) { this.antecedents = antecedents; }

    public List<String> getAllergies() { return allergies; }
    public void setAllergies(List<String> allergies) { this.allergies = allergies; }

    public List<MedicalImage> getImages() { return images == null ? (images = new ArrayList<>()) : images; }
    public void setImages(List<MedicalImage> images) { this.images = images; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
