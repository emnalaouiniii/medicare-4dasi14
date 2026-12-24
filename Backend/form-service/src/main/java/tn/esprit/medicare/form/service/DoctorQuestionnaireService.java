package tn.esprit.medicare.form.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.form.dto.DoctorQuestionnaireRequest;
import tn.esprit.medicare.form.entity.DoctorQuestionnaire;
import tn.esprit.medicare.form.exception.BadRequestException;
import tn.esprit.medicare.form.exception.ResourceNotFoundException;
import tn.esprit.medicare.form.repository.DoctorQuestionnaireRepository;

import java.util.List;

@Service
@Transactional
public class DoctorQuestionnaireService {

    private final DoctorQuestionnaireRepository repository;
    private final UserCheck userCheck;

    public DoctorQuestionnaireService(DoctorQuestionnaireRepository repository, UserCheck userCheck) {
        this.repository = repository;
        this.userCheck = userCheck;
    }

    public DoctorQuestionnaire create(DoctorQuestionnaireRequest r) {
        validate(r);
        DoctorQuestionnaire q = new DoctorQuestionnaire();
        apply(q, r);
        return repository.save(q);
    }

    @Transactional(readOnly = true)
    public List<DoctorQuestionnaire> getAll(Long patientId, Long doctorId) {
        if (patientId != null) return repository.findByPatientIdOrderByCreatedAtDesc(patientId);
        if (doctorId != null) return repository.findByDoctorIdOrderByCreatedAtDesc(doctorId);
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public DoctorQuestionnaire getById(Long id) {
        return findOrThrow(id);
    }

    public DoctorQuestionnaire update(Long id, DoctorQuestionnaireRequest r) {
        DoctorQuestionnaire q = findOrThrow(id);
        validate(r);
        apply(q, r);
        return repository.save(q);
    }

    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    private void validate(DoctorQuestionnaireRequest r) {
        if (r.followUpRequired() && r.followUpDate() == null) {
            throw new BadRequestException("followUpDate est obligatoire quand followUpRequired = true");
        }
        userCheck.requirePatientAndDoctor(r.patientId(), r.doctorId());
    }

    private void apply(DoctorQuestionnaire q, DoctorQuestionnaireRequest r) {
        q.setDoctorId(r.doctorId());
        q.setPatientId(r.patientId());
        q.setAppointmentId(r.appointmentId());
        q.setExamination(r.examination());
        q.setDiagnosis(r.diagnosis());
        q.setTreatmentPlan(r.treatmentPlan());
        q.setRecommendations(r.recommendations());
        q.setFollowUpRequired(r.followUpRequired());
        q.setFollowUpDate(r.followUpRequired() ? r.followUpDate() : null);
    }

    private DoctorQuestionnaire findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Questionnaire médecin introuvable avec l'id " + id));
    }
}
