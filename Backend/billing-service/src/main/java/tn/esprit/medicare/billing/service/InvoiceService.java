package tn.esprit.medicare.billing.service;

import tn.esprit.medicare.billing.messaging.PaymentEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.billing.client.UserClient;
import tn.esprit.medicare.billing.client.UserDto;
import tn.esprit.medicare.billing.dto.InvoiceRequest;
import tn.esprit.medicare.billing.dto.InvoiceResponse;
import tn.esprit.medicare.billing.dto.InvoiceUpdateRequest;
import tn.esprit.medicare.billing.dto.PaymentRequest;
import tn.esprit.medicare.billing.entity.Invoice;
import tn.esprit.medicare.billing.entity.Payment;
import tn.esprit.medicare.billing.enums.InvoiceStatus;
import tn.esprit.medicare.billing.exception.ConflictException;
import tn.esprit.medicare.billing.exception.ResourceNotFoundException;
import tn.esprit.medicare.billing.mapper.InvoiceMapper;
import tn.esprit.medicare.billing.repository.InvoiceRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Prochaine étape : créer la facture automatiquement en consommant appointment.booked (Kafka)
 * et publier payment.completed après paiement.
 */
@Service
@Transactional
public class InvoiceService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;
    @org.springframework.beans.factory.annotation.Value("${medicare.messaging.enabled:false}")
    private boolean messagingEnabled;


    private final InvoiceRepository repository;
    private final UserClient userClient;
    private final InvoiceMapper mapper;

    public InvoiceService(InvoiceRepository repository, UserClient userClient, InvoiceMapper mapper) {
        this.repository = repository;
        this.userClient = userClient;
        this.mapper = mapper;
    }

    public InvoiceResponse create(InvoiceRequest r) {
        if (repository.existsByAppointmentId(r.appointmentId())) {
            throw new ConflictException("Une facture existe déjà pour le rendez-vous " + r.appointmentId());
        }
        BigDecimal amount = r.amount();
        UserDto doctor = userClient.getUser(r.doctorId());
        if (!"DOCTOR".equals(doctor.role())) {
            throw new ResourceNotFoundException("Médecin introuvable avec l'id " + r.doctorId());
        }
        if (!userClient.exists(r.patientId(), "PATIENT")) {
            throw new ResourceNotFoundException("Patient introuvable avec l'id " + r.patientId());
        }
        if (amount == null) {
            // Montant non fourni : tarif de consultation du médecin (user-service)
            amount = doctor.consultationFee();
        }
        Invoice i = new Invoice();
        i.setPatientId(r.patientId());
        i.setDoctorId(r.doctorId());
        i.setAppointmentId(r.appointmentId());
        i.setAmount(amount);
        i.setIssueDate(LocalDate.now());
        i.setStatus(InvoiceStatus.UNPAID);
        return mapper.toResponse(repository.save(i));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAll(InvoiceStatus status) {
        List<Invoice> list = status == null ? repository.findAll() : repository.findByStatusOrderByIssueDateDesc(status);
        return list.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getByDoctor(Long doctorId) {
        return repository.findByDoctorIdOrderByIssueDateDesc(doctorId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getByPatient(Long patientId) {
        return repository.findByPatientIdOrderByIssueDateDesc(patientId).stream().map(mapper::toResponse).toList();
    }

    public InvoiceResponse update(Long id, InvoiceUpdateRequest r) {
        Invoice i = findOrThrow(id);
        requireUnpaid(i);
        i.setAmount(r.amount());
        return mapper.toResponse(repository.save(i));
    }

    public InvoiceResponse pay(Long id, PaymentRequest r) {
        Invoice i = findOrThrow(id);
        requireUnpaid(i);
        Payment p = new Payment();
        p.setMethod(r.method());
        p.setAmount(i.getAmount());
        p.setPaidAt(LocalDateTime.now());
        i.setPayment(p);
        i.setStatus(InvoiceStatus.PAID);
        if (messagingEnabled) em.persist(new PaymentEvent(i.getId(), i.getPatientId()));
        return mapper.toResponse(repository.save(i), messagingEnabled);
    }

    public InvoiceResponse cancel(Long id) {
        Invoice i = findOrThrow(id);
        requireUnpaid(i);
        i.setStatus(InvoiceStatus.CANCELLED);
        return mapper.toResponse(repository.save(i));
    }

    public void delete(Long id) {
        Invoice i = findOrThrow(id);
        if (i.getStatus() == InvoiceStatus.PAID) {
            throw new ConflictException("Impossible de supprimer une facture payée");
        }
        repository.delete(i);
    }

    private void requireUnpaid(Invoice i) {
        if (i.getStatus() != InvoiceStatus.UNPAID) {
            throw new ConflictException("La facture " + i.getId() + " est déjà " + i.getStatus());
        }
    }

    private Invoice findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facture introuvable avec l'id " + id));
    }
}
