package tn.esprit.medicare.form.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.form.dto.PatientQuestionnaireRequest;
import tn.esprit.medicare.form.entity.PatientQuestionnaire;
import tn.esprit.medicare.form.exception.ResourceNotFoundException;
import tn.esprit.medicare.form.repository.PatientQuestionnaireRepository;

import java.util.List;

@Service
@Transactional
public class PatientQuestionnaireService {

    private final PatientQuestionnaireRepository repository;
    private final UserCheck userCheck;

    public PatientQuestionnaireService(PatientQuestionnaireRepository repository, UserCheck userCheck) {
        this.repository = repository;
        this.userCheck = userCheck;
    }

    public PatientQuestionnaire create(PatientQuestionnaireRequest r) {
        userCheck.requirePatientAndDoctor(r.patientId(), r.doctorId());
        PatientQuestionnaire q = new PatientQuestionnaire();
        apply(q, r);
        return repository.save(q);
    }

    @Transactional(readOnly = true)
    public List<PatientQuestionnaire> getAll(Long patientId, Long doctorId) {
        if (patientId != null) return repository.findByPatientIdOrderBySubmittedAtDesc(patientId);
        if (doctorId != null) return repository.findByDoctorIdOrderBySubmittedAtDesc(doctorId);
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public PatientQuestionnaire getById(Long id) {
        return findOrThrow(id);
    }

    public PatientQuestionnaire update(Long id, PatientQuestionnaireRequest r) {
        PatientQuestionnaire q = findOrThrow(id);
        userCheck.requirePatientAndDoctor(r.patientId(), r.doctorId());
        apply(q, r);
        return repository.save(q);
    }

    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    private void apply(PatientQuestionnaire q, PatientQuestionnaireRequest r) {
        q.setPatientId(r.patientId());
        q.setDoctorId(r.doctorId());
        q.setAppointmentId(r.appointmentId());
        q.setSymptoms(r.symptoms());
        q.setSymptomDuration(r.symptomDuration());
        q.setPainLevel(r.painLevel());
        q.setCurrentTreatments(r.currentTreatments());
        q.setAllergies(r.allergies());
        q.setComments(r.comments());
    }

    private PatientQuestionnaire findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Questionnaire patient introuvable avec l'id " + id));
    }
}
