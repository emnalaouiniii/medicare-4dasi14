package tn.esprit.medicare.prescription.service;

import tn.esprit.medicare.prescription.messaging.PrescriptionEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.prescription.client.UserClient;
import tn.esprit.medicare.prescription.dto.PrescriptionRequest;
import tn.esprit.medicare.prescription.dto.PrescriptionResponse;
import tn.esprit.medicare.prescription.entity.Prescription;
import tn.esprit.medicare.prescription.enums.PrescriptionStatus;
import tn.esprit.medicare.prescription.exception.ConflictException;
import tn.esprit.medicare.prescription.exception.ResourceNotFoundException;
import tn.esprit.medicare.prescription.mapper.PrescriptionMapper;
import tn.esprit.medicare.prescription.repository.PrescriptionRepository;

import tn.esprit.medicare.prescription.dto.ItemResponse;
import tn.esprit.medicare.prescription.dto.PrescriptionItemDto;
import tn.esprit.medicare.prescription.entity.PrescriptionItem;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Ordonnances : le patient et le médecin sont vérifiés dans user-service (OpenFeign). */
@Service
@Transactional
public class PrescriptionService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;
    @org.springframework.beans.factory.annotation.Value("${medicare.messaging.enabled:false}")
    private boolean messagingEnabled;


    private final PrescriptionRepository repository;
    private final UserClient userClient;
    private final PrescriptionMapper mapper;

    public PrescriptionService(PrescriptionRepository repository, UserClient userClient, PrescriptionMapper mapper) {
        this.repository = repository;
        this.userClient = userClient;
        this.mapper = mapper;
    }

    public PrescriptionResponse create(PrescriptionRequest r) {
        if (!userClient.exists(r.patientId(), "PATIENT")) {
            throw new ResourceNotFoundException("Patient introuvable avec l'id " + r.patientId());
        }
        if (!userClient.exists(r.doctorId(), "DOCTOR")) {
            throw new ResourceNotFoundException("Médecin introuvable avec l'id " + r.doctorId());
        }
        Prescription p = new Prescription();
        mapper.update(p, r);
        p.setIssueDate(LocalDate.now());
        p.setStatus(PrescriptionStatus.ISSUED);
        var saved = repository.save(p);
        if (messagingEnabled) em.persist(new PrescriptionEvent(saved.getId(), saved.getPatientId()));
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getAll(Long doctorId, PrescriptionStatus status) {
        List<Prescription> list;
        if (doctorId != null) {
            list = repository.findByDoctorIdOrderByIssueDateDesc(doctorId);
        } else if (status != null) {
            list = repository.findByStatus(status);
        } else {
            list = repository.findAll();
        }
        return list.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PrescriptionResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getByPatient(Long patientId) {
        return repository.findByPatientIdOrderByIssueDateDesc(patientId).stream().map(mapper::toResponse).toList();
    }

    public PrescriptionResponse update(Long id, PrescriptionRequest r) {
        Prescription p = findOrThrow(id);
        requireIssued(p);
        mapper.update(p, r);
        return mapper.toResponse(repository.save(p));
    }

    /** Le pharmacien délivre l'ordonnance : ISSUED → DISPENSED. */
    public PrescriptionResponse dispense(Long id) {
        Prescription p = findOrThrow(id);
        requireIssued(p);
        p.setStatus(PrescriptionStatus.DISPENSED);
        p.setDispensedAt(LocalDateTime.now());
        return mapper.toResponse(repository.save(p));
    }

    public void delete(Long id) {
        Prescription p = findOrThrow(id);
        requireIssued(p);
        repository.delete(p);
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> items(Long id) {
        return findOrThrow(id).getItems().stream().map(ItemResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ItemResponse getItem(Long id, Long itemId) {
        return ItemResponse.from(findItem(findOrThrow(id), itemId));
    }

    private Prescription editable(Long id) {
        Prescription p = em.find(Prescription.class, id, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (p == null) throw new ResourceNotFoundException("Ordonnance introuvable : " + id);
        requireIssued(p);
        return p;
    }

    private PrescriptionItem findItem(Prescription p, Long itemId) {
        return p.getItems().stream().filter(i -> itemId.equals(i.getId())).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Ligne introuvable : " + itemId));
    }

    private void apply(PrescriptionItem item, PrescriptionItemDto request) {
        item.setMedicationName(request.medicationName());
        item.setDosage(request.dosage());
        item.setDuration(request.duration());
    }

    public ItemResponse addItem(Long id, PrescriptionItemDto request) {
        var p = editable(id);
        var item = new PrescriptionItem();
        apply(item, request);
        p.addItem(item);
        em.persist(item);
        return ItemResponse.from(item);
    }

    public ItemResponse updateItem(Long id, Long itemId, PrescriptionItemDto request) {
        var item = findItem(editable(id), itemId);
        apply(item, request);
        return ItemResponse.from(item);
    }

    public void removeItem(Long id, Long itemId) {
        var p = editable(id);
        var item = findItem(p, itemId);
        if (p.getItems().size() == 1) throw new ConflictException("Une ordonnance doit garder au moins une ligne");
        p.getItems().remove(item);
    }

    private void requireIssued(Prescription p) {
        if (p.getStatus() == PrescriptionStatus.DISPENSED) {
            throw new ConflictException("L'ordonnance " + p.getId() + " a déjà été délivrée");
        }
    }

    private Prescription findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ordonnance introuvable avec l'id " + id));
    }
}
