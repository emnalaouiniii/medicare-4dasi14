package tn.esprit.medicare.appointment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.appointment.client.SlotDto;
import tn.esprit.medicare.appointment.client.UserClient;
import tn.esprit.medicare.appointment.dto.AppointmentRequest;
import tn.esprit.medicare.appointment.dto.AppointmentResponse;
import tn.esprit.medicare.appointment.dto.AppointmentUpdateRequest;
import tn.esprit.medicare.appointment.entity.Appointment;
import tn.esprit.medicare.appointment.entity.AppointmentHistory;
import tn.esprit.medicare.appointment.enums.AppointmentStatus;
import tn.esprit.medicare.appointment.exception.ConflictException;
import tn.esprit.medicare.appointment.exception.ResourceNotFoundException;
import tn.esprit.medicare.appointment.mapper.AppointmentMapper;
import tn.esprit.medicare.appointment.repository.AppointmentHistoryRepository;
import tn.esprit.medicare.appointment.repository.AppointmentRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Orchestrateur de la réservation :
 * 1. vérifie le patient et le médecin (synchrone, user-service)
 * 2. vérifie puis réserve le créneau (synchrone, user-service)
 * 3. enregistre le rendez-vous + une ligne d'historique
 */
@Service
@Transactional
public class AppointmentService {

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;

    @org.springframework.beans.factory.annotation.Value("${medicare.messaging.enabled:false}")
    private boolean messaging;

    private final AppointmentRepository repository;
    private final AppointmentHistoryRepository historyRepository;
    private final UserClient userClient;
    private final AppointmentMapper mapper;

    public AppointmentService(AppointmentRepository repository, AppointmentHistoryRepository historyRepository,
                              UserClient userClient, AppointmentMapper mapper) {
        this.repository = repository;
        this.historyRepository = historyRepository;
        this.userClient = userClient;
        this.mapper = mapper;
    }

    public AppointmentResponse book(AppointmentRequest r) {
        if (!userClient.exists(r.patientId(), "PATIENT")) {
            throw new ResourceNotFoundException("Patient introuvable avec l'id " + r.patientId());
        }
        if (!userClient.exists(r.doctorId(), "DOCTOR")) {
            throw new ResourceNotFoundException("Médecin introuvable avec l'id " + r.doctorId());
        }
        SlotDto slot = userClient.getSlot(r.availabilityId());
        if (!slot.doctorId().equals(r.doctorId())) {
            throw new ConflictException("Le créneau " + r.availabilityId() + " n'appartient pas au médecin " + r.doctorId());
        }
        if (!"FREE".equals(slot.status())) {
            throw new ConflictException("Le créneau " + r.availabilityId() + " est déjà réservé");
        }
        userClient.book(slot.id());

        Appointment a = new Appointment();
        a.setPatientId(r.patientId());
        a.setDoctorId(r.doctorId());
        a.setAvailabilityId(slot.id());
        a.setDateTime(LocalDateTime.of(slot.date(), slot.startTime()));
        a.setReason(r.reason());
        a.setStatus(AppointmentStatus.CONFIRMED);
        Appointment saved = repository.save(a);
        historyRepository.save(new AppointmentHistory(saved, null, AppointmentStatus.CONFIRMED, "Rendez-vous réservé"));
        if (messaging) em.persist(new tn.esprit.medicare.appointment.messaging.BookingEvent(saved));
        return mapper.toResponse(saved, messaging);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAll(AppointmentStatus status) {
        List<Appointment> list = status == null ? repository.findAll() : repository.findByStatusOrderByDateTimeAsc(status);
        return list.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getByPatient(Long patientId) {
        return repository.findByPatientIdOrderByDateTimeDesc(patientId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getByDoctor(Long doctorId, LocalDate date) {
        List<Appointment> list = date == null
                ? repository.findByDoctorIdOrderByDateTimeAsc(doctorId)
                : repository.findByDoctorIdAndDateTimeBetweenOrderByDateTimeAsc(
                        doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        return list.stream().map(mapper::toResponse).toList();
    }

    public AppointmentResponse update(Long id, AppointmentUpdateRequest r) {
        Appointment a = findOrThrow(id);
        requireActive(a);
        a.setReason(r.reason());
        return mapper.toResponse(repository.save(a));
    }

    public AppointmentResponse cancel(Long id) {
        Appointment a = findOrThrow(id);
        requireActive(a);
        userClient.release(a.getAvailabilityId());
        return changeStatus(a, AppointmentStatus.CANCELLED, "Annulé, créneau libéré");
    }

    public AppointmentResponse complete(Long id) {
        Appointment a = findOrThrow(id);
        requireActive(a);
        return changeStatus(a, AppointmentStatus.COMPLETED, "Consultation terminée");
    }

    public void delete(Long id) {
        Appointment a = findOrThrow(id);
        if (a.getStatus() == AppointmentStatus.CONFIRMED || a.getStatus() == AppointmentStatus.PENDING) {
            userClient.release(a.getAvailabilityId());
        }
        historyRepository.deleteByAppointment_Id(a.getId());
        repository.delete(a);
    }

    @Transactional(readOnly = true)
    public List<AppointmentHistory> getHistory(Long id) {
        findOrThrow(id);
        return historyRepository.findByAppointment_IdOrderByChangedAtAsc(id);
    }

    private AppointmentResponse changeStatus(Appointment a, AppointmentStatus newStatus, String comment) {
        AppointmentStatus old = a.getStatus();
        a.setStatus(newStatus);
        Appointment saved = repository.save(a);
        historyRepository.save(new AppointmentHistory(saved, old, newStatus, comment));
        return mapper.toResponse(saved);
    }

    private void requireActive(Appointment a) {
        if (a.getStatus() == AppointmentStatus.CANCELLED || a.getStatus() == AppointmentStatus.COMPLETED) {
            throw new ConflictException("Le rendez-vous " + a.getId() + " est déjà " + a.getStatus());
        }
    }

    private Appointment findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rendez-vous introuvable avec l'id " + id));
    }
}
