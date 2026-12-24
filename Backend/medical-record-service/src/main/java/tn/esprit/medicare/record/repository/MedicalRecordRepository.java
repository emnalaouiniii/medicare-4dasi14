package tn.esprit.medicare.record.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.medicare.record.document.MedicalRecord;

import java.util.Optional;

public interface MedicalRecordRepository extends MongoRepository<MedicalRecord, String> {

    Optional<MedicalRecord> findByPatientId(Long patientId);

    boolean existsByPatientId(Long patientId);
}
