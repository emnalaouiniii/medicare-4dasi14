package tn.esprit.medicare.form.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.form.entity.PatientQuestionnaire;

import java.util.List;

public interface PatientQuestionnaireRepository extends JpaRepository<PatientQuestionnaire, Long> {

    List<PatientQuestionnaire> findByPatientIdOrderBySubmittedAtDesc(Long patientId);

    List<PatientQuestionnaire> findByDoctorIdOrderBySubmittedAtDesc(Long doctorId);
}
