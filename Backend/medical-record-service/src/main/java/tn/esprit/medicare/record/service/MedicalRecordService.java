package tn.esprit.medicare.record.service;

import org.springframework.stereotype.Service;
import tn.esprit.medicare.record.client.UserClient;
import tn.esprit.medicare.record.document.Consultation;
import tn.esprit.medicare.record.document.MedicalRecord;
import tn.esprit.medicare.record.dto.ConsultationRequest;
import tn.esprit.medicare.record.dto.MedicalRecordRequest;
import tn.esprit.medicare.record.dto.MedicalRecordUpdateRequest;
import tn.esprit.medicare.record.exception.ConflictException;
import tn.esprit.medicare.record.exception.ResourceNotFoundException;
import tn.esprit.medicare.record.repository.ConsultationRepository;
import tn.esprit.medicare.record.repository.MedicalRecordRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MedicalRecordService {

    private final MedicalRecordRepository repository;
    private final ConsultationRepository consultationRepository;
    private final UserClient userClient;
    private final ImagingService imagingService;

    public MedicalRecordService(MedicalRecordRepository repository, ConsultationRepository consultationRepository,
                                UserClient userClient, ImagingService imagingService) {
        this.repository = repository;
        this.consultationRepository = consultationRepository;
        this.userClient = userClient;
        this.imagingService = imagingService;
    }

    // ---------- Dossier ----------

    public MedicalRecord create(MedicalRecordRequest r) {
        if (!userClient.exists(r.patientId(), "PATIENT")) {
            throw new ResourceNotFoundException("Patient introuvable avec l'id " + r.patientId());
        }
        if (repository.existsByPatientId(r.patientId())) {
            throw new ConflictException("Le patient " + r.patientId() + " a déjà un dossier médical");
        }
        MedicalRecord m = new MedicalRecord();
        m.setPatientId(r.patientId());
        m.setBloodPressure(r.bloodPressure());
        m.setAntecedents(copy(r.antecedents()));
        m.setAllergies(copy(r.allergies()));
        m.setCreatedAt(LocalDateTime.now());
        m.setUpdatedAt(m.getCreatedAt());
        return repository.save(m);
    }

    public List<MedicalRecord> getAll() {
        return repository.findAll();
    }

    public MedicalRecord getById(String id) {
        return findOrThrow(id);
    }

    public MedicalRecord getByPatient(Long patientId) {
        return repository.findByPatientId(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun dossier médical pour le patient " + patientId));
    }

    public MedicalRecord update(String id, MedicalRecordUpdateRequest r) {
        MedicalRecord m = findOrThrow(id);
        m.setBloodPressure(r.bloodPressure());
        if (r.antecedents() != null) m.setAntecedents(copy(r.antecedents()));
        if (r.allergies() != null) m.setAllergies(copy(r.allergies()));
        m.setUpdatedAt(LocalDateTime.now());
        return repository.save(m);
    }

    /** Supprime le dossier et ses consultations. */
    public void delete(String id) {
        MedicalRecord m = findOrThrow(id);
        consultationRepository.deleteByRecordId(id);
        imagingService.deleteAllOf(id);
        repository.delete(m);
    }

    // ---------- Consultations ----------

    public Consultation addConsultation(String recordId, ConsultationRequest r) {
        MedicalRecord m = findOrThrow(recordId);
        if (!userClient.exists(r.doctorId(), "DOCTOR")) {
            throw new ResourceNotFoundException("Médecin introuvable avec l'id " + r.doctorId());
        }
        Consultation c = new Consultation();
        c.setRecordId(m.getId());
        c.setPatientId(m.getPatientId());
        c.setDoctorId(r.doctorId());
        c.setAppointmentId(r.appointmentId());
        c.setDate(r.date() == null ? LocalDateTime.now() : r.date());
        c.setDiagnosis(r.diagnosis());
        c.setNotes(r.notes());
        return consultationRepository.save(c);
    }

    public List<Consultation> getConsultations(String recordId) {
        findOrThrow(recordId);
        return consultationRepository.findByRecordIdOrderByDateDesc(recordId);
    }

    public Consultation updateConsultation(String consultationId, ConsultationRequest r) {
        Consultation c = findConsultation(consultationId);
        c.setDoctorId(r.doctorId());
        c.setAppointmentId(r.appointmentId());
        if (r.date() != null) c.setDate(r.date());
        c.setDiagnosis(r.diagnosis());
        c.setNotes(r.notes());
        return consultationRepository.save(c);
    }

    public void deleteConsultation(String consultationId) {
        consultationRepository.delete(findConsultation(consultationId));
    }

    private Consultation findConsultation(String id) {
        return consultationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation introuvable avec l'id " + id));
    }

    private MedicalRecord findOrThrow(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier médical introuvable avec l'id " + id));
    }

    private static List<String> copy(List<String> list) {
        return list == null ? new ArrayList<>() : new ArrayList<>(list);
    }
}
