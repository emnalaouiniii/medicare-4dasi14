package tn.esprit.medicare.record.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.medicare.record.document.Consultation;

import java.util.List;

public interface ConsultationRepository extends MongoRepository<Consultation, String> {

    List<Consultation> findByRecordIdOrderByDateDesc(String recordId);

    void deleteByRecordId(String recordId);
}
