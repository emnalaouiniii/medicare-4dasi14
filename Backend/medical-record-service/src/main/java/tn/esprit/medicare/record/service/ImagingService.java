package tn.esprit.medicare.record.service;

import com.mongodb.client.gridfs.model.GridFSFile;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.medicare.record.client.UserClient;
import tn.esprit.medicare.record.document.MedicalImage;
import tn.esprit.medicare.record.document.MedicalRecord;
import tn.esprit.medicare.record.enums.ImageType;
import tn.esprit.medicare.record.exception.BadRequestException;
import tn.esprit.medicare.record.exception.ResourceNotFoundException;
import tn.esprit.medicare.record.repository.MedicalRecordRepository;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

/**
 * Imagerie médicale : le médecin ajoute des résultats de scanner, IRM, radio...
 * - le fichier (image ou PDF) est stocké dans MongoDB GridFS (découpé en morceaux de 255 Ko) ;
 * - les informations (type, titre, date, médecin) sont ajoutées dans le dossier médical.
 */
@Service
public class ImagingService {

    /** Formats affichables dans le navigateur (les fichiers DICOM .dcm doivent être exportés en image). */
    private static final Set<String> TYPES = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");
    private static final long MAX = 10L * 1024 * 1024;

    private final MedicalRecordRepository repository;
    private final GridFsTemplate gridFs;
    private final UserClient userClient;

    public ImagingService(MedicalRecordRepository repository, GridFsTemplate gridFs, UserClient userClient) {
        this.repository = repository;
        this.gridFs = gridFs;
        this.userClient = userClient;
    }

    public MedicalImage upload(String recordId, MultipartFile file, ImageType type, String title,
                               String description, Long doctorId, LocalDate takenAt) {
        MedicalRecord record = findRecord(recordId);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Le fichier est vide");
        }
        if (!TYPES.contains(file.getContentType())) {
            throw new BadRequestException("Format accepté : JPEG, PNG, WebP ou PDF");
        }
        if (file.getSize() > MAX) {
            throw new BadRequestException("Le fichier doit faire 10 Mo maximum");
        }
        if (title == null || title.isBlank()) {
            throw new BadRequestException("Le titre est obligatoire (ex. IRM du genou droit)");
        }
        if (!userClient.exists(doctorId, "DOCTOR")) {
            throw new ResourceNotFoundException("Médecin introuvable avec l'id " + doctorId);
        }
        ObjectId fileId;
        try (InputStream in = file.getInputStream()) {
            Document meta = new Document("recordId", recordId)
                    .append("patientId", record.getPatientId())
                    .append("type", type.name());
            fileId = gridFs.store(in, file.getOriginalFilename(), file.getContentType(), meta);
        } catch (IOException e) {
            throw new BadRequestException("Impossible de lire le fichier");
        }
        MedicalImage img = new MedicalImage();
        img.setId(UUID.randomUUID().toString());
        img.setFileId(fileId.toHexString());
        img.setType(type);
        img.setTitle(title.trim());
        img.setDescription(description == null || description.isBlank() ? null : description.trim());
        img.setFileName(file.getOriginalFilename());
        img.setContentType(file.getContentType());
        img.setSize(file.getSize());
        img.setDoctorId(doctorId);
        img.setTakenAt(takenAt != null ? takenAt : LocalDate.now());
        img.setUploadedAt(LocalDateTime.now());
        record.getImages().add(img);
        record.setUpdatedAt(LocalDateTime.now());
        repository.save(record);
        return img;
    }

    /** Images du dossier, la plus récente d'abord. */
    public List<MedicalImage> list(String recordId) {
        return findRecord(recordId).getImages().stream()
                .sorted(Comparator.comparing(MedicalImage::getUploadedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    /** Fichier d'une image (lu depuis GridFS). */
    public GridFsResource file(String recordId, String imageId) {
        MedicalImage img = findImage(findRecord(recordId), imageId);
        GridFSFile f = gridFs.findOne(query(where("_id").is(new ObjectId(img.getFileId()))));
        if (f == null) {
            throw new ResourceNotFoundException("Fichier introuvable dans GridFS");
        }
        return gridFs.getResource(f);
    }

    public MedicalImage get(String recordId, String imageId) {
        return findImage(findRecord(recordId), imageId);
    }

    public void delete(String recordId, String imageId) {
        MedicalRecord record = findRecord(recordId);
        MedicalImage img = findImage(record, imageId);
        gridFs.delete(query(where("_id").is(new ObjectId(img.getFileId()))));
        record.getImages().remove(img);
        record.setUpdatedAt(LocalDateTime.now());
        repository.save(record);
    }

    /** Appelé quand un dossier est supprimé : supprime aussi ses fichiers. */
    public void deleteAllOf(String recordId) {
        gridFs.delete(query(where("metadata.recordId").is(recordId)));
    }

    private MedicalRecord findRecord(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier médical introuvable avec l'id " + id));
    }

    private MedicalImage findImage(MedicalRecord record, String imageId) {
        return record.getImages().stream().filter(i -> i.getId().equals(imageId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Image introuvable avec l'id " + imageId));
    }
}
