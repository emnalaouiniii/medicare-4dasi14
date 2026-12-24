package tn.esprit.medicare.form.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.form.entity.DoctorQuestionnaire;

import java.util.List;

public interface DoctorQuestionnaireRepository extends JpaRepository<DoctorQuestionnaire, Long> {

    List<DoctorQuestionnaire> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    List<DoctorQuestionnaire> findByDoctorIdOrderByCreatedAtDesc(Long doctorId);
}
