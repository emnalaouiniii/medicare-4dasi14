package tn.esprit.medicare.record.document;

import tn.esprit.medicare.record.enums.ImageType;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Résultat d'imagerie (scanner, IRM...) ajouté par un médecin.
 * Ce n'est PAS une collection : c'est un sous-document embarqué dans le dossier médical
 * (MedicalRecord.images). Le fichier lui-même est stocké dans GridFS (fileId).
 */
public class MedicalImage {

    /** Identifiant de l'image dans le dossier (UUID). */
    private String id;
    /** Identifiant du fichier dans GridFS (collections fs.files / fs.chunks). */
    private String fileId;
    private ImageType type;
    private String title;
    private String description;
    private String fileName;
    private String contentType;
    private long size;
    /** Médecin qui a ajouté l'image (user-service, rôle DOCTOR). */
    private Long doctorId;
    /** Date de l'examen. */
    private LocalDate takenAt;
    private LocalDateTime uploadedAt;

    public MedicalImage() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFileId() { return fileId; }
    public void setFileId(String fileId) { this.fileId = fileId; }

    public ImageType getType() { return type; }
    public void setType(ImageType type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public LocalDate getTakenAt() { return takenAt; }
    public void setTakenAt(LocalDate takenAt) { this.takenAt = takenAt; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
}
