package tn.esprit.medicare.certificate.service;

import tn.esprit.medicare.certificate.messaging.CertificateEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.certificate.client.UserClient;
import tn.esprit.medicare.certificate.dto.CertificateRequestCreate;
import tn.esprit.medicare.certificate.dto.CertificateRequestUpdate;
import tn.esprit.medicare.certificate.dto.IssueCertificateRequest;
import tn.esprit.medicare.certificate.entity.Certificate;
import tn.esprit.medicare.certificate.entity.CertificateRequest;
import tn.esprit.medicare.certificate.enums.CertificateType;
import tn.esprit.medicare.certificate.enums.RequestStatus;
import tn.esprit.medicare.certificate.exception.BadRequestException;
import tn.esprit.medicare.certificate.exception.ConflictException;
import tn.esprit.medicare.certificate.exception.ResourceNotFoundException;
import tn.esprit.medicare.certificate.repository.CertificateRepository;
import tn.esprit.medicare.certificate.repository.CertificateRequestRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Parcours : le patient DEMANDE un certificat (PENDING) -> le médecin le DÉLIVRE (APPROVED,
 * un Certificate imprimable est créé) ou le REFUSE (REJECTED avec un commentaire).
 */
@Service
@Transactional
public class CertificateService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;
    @org.springframework.beans.factory.annotation.Value("${medicare.messaging.enabled:false}")
    private boolean messagingEnabled;


    private final CertificateRequestRepository requests;
    private final CertificateRepository certificates;
    private final UserClient userClient;

    public CertificateService(CertificateRequestRepository requests, CertificateRepository certificates, UserClient userClient) {
        this.requests = requests;
        this.certificates = certificates;
        this.userClient = userClient;
    }

    // ------------------------------------------------------------- demandes

    public CertificateRequest createRequest(CertificateRequestCreate r) {
        if (!userClient.exists(r.patientId(), "PATIENT")) {
            throw new ResourceNotFoundException("Patient introuvable avec l'id " + r.patientId());
        }
        if (!userClient.exists(r.doctorId(), "DOCTOR")) {
            throw new ResourceNotFoundException("Médecin introuvable avec l'id " + r.doctorId());
        }
        CertificateRequest req = new CertificateRequest();
        req.setPatientId(r.patientId());
        req.setDoctorId(r.doctorId());
        req.setAppointmentId(r.appointmentId());
        req.setType(r.type());
        req.setReason(r.reason());
        req.setStatus(RequestStatus.PENDING);
        return requests.save(req);
    }

    @Transactional(readOnly = true)
    public List<CertificateRequest> getRequests(Long patientId, Long doctorId, RequestStatus status) {
        if (patientId != null) return requests.findByPatientIdOrderByRequestedAtDesc(patientId);
        if (doctorId != null && status != null) return requests.findByDoctorIdAndStatusOrderByRequestedAtAsc(doctorId, status);
        if (doctorId != null) return requests.findByDoctorIdOrderByRequestedAtDesc(doctorId);
        if (status != null) return requests.findByStatusOrderByRequestedAtAsc(status);
        return requests.findAll();
    }

    @Transactional(readOnly = true)
    public CertificateRequest getRequest(Long id) {
        return findRequest(id);
    }

    /** Le médecin délivre le certificat : la demande passe à APPROVED. */
    public CertificateRequest updateRequest(Long id, String authorization, CertificateRequestUpdate update) {
        var patient = userClient.current(authorization);
        var request = findPending(id);
        if (!"PATIENT".equals(patient.role()) || !request.getPatientId().equals(patient.id())) {
            throw new RequestForbidden();
        }
        request.setType(update.type());
        request.setReason(update.reason().trim());
        return requests.save(request);
    }

    public static class RequestForbidden extends RuntimeException {}

    public Certificate issue(Long requestId, IssueCertificateRequest r) {
        CertificateRequest req = findPending(requestId);
        int days = r.restDays() == null ? 0 : r.restDays();
        if (req.getType() == CertificateType.ARRET_TRAVAIL && (days <= 0 || r.startDate() == null)) {
            throw new BadRequestException("Un arrêt de travail demande restDays > 0 et startDate");
        }
        Certificate c = new Certificate();
        c.setRequest(req);
        c.setPatientId(req.getPatientId());
        c.setDoctorId(req.getDoctorId());
        c.setType(req.getType());
        c.setContent(r.content());
        c.setRestDays(days);
        c.setStartDate(r.startDate());
        c.setEndDate(r.startDate() != null && days > 0 ? r.startDate().plusDays(days - 1L) : r.startDate());
        Certificate saved = certificates.save(c);
        saved.setNumber(String.format("CERT-%d-%05d", LocalDate.now().getYear(), saved.getId()));
        req.setStatus(RequestStatus.APPROVED);
        req.setProcessedAt(LocalDateTime.now());
        requests.save(req);
        if (messagingEnabled) {
            em.persist(new CertificateEvent(saved.getId(), saved.getPatientId()));
            saved.setNotificationQueued(true);
        }
        return certificates.save(saved);
    }

    /** Le médecin refuse la demande. */
    public CertificateRequest reject(Long requestId, String comment) {
        CertificateRequest req = findPending(requestId);
        req.setStatus(RequestStatus.REJECTED);
        req.setDoctorComment(comment);
        req.setProcessedAt(LocalDateTime.now());
        return requests.save(req);
    }

    /** Supprimer une demande (impossible si un certificat a été délivré). */
    public void deleteRequest(Long id) {
        CertificateRequest req = findRequest(id);
        if (req.getStatus() == RequestStatus.APPROVED) {
            throw new ConflictException("Demande déjà acceptée : supprimez d'abord le certificat");
        }
        requests.delete(req);
    }

    // ------------------------------------------------------------- certificats

    @Transactional(readOnly = true)
    public List<Certificate> getCertificates(Long patientId, Long doctorId) {
        if (patientId != null) return certificates.findByPatientIdOrderByIssuedAtDesc(patientId);
        if (doctorId != null) return certificates.findByDoctorIdOrderByIssuedAtDesc(doctorId);
        return certificates.findAll();
    }

    @Transactional(readOnly = true)
    public Certificate getCertificate(Long id) {
        return certificates.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Certificat introuvable avec l'id " + id));
    }

    /** Supprimer un certificat : la demande repasse à PENDING (le médecin peut le refaire). */
    public void deleteCertificate(Long id) {
        Certificate c = getCertificate(id);
        CertificateRequest req = c.getRequest();
        certificates.delete(c);
        req.setStatus(RequestStatus.PENDING);
        req.setProcessedAt(null);
        requests.save(req);
    }

    private CertificateRequest findRequest(Long id) {
        return requests.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande de certificat introuvable avec l'id " + id));
    }

    private CertificateRequest findPending(Long id) {
        CertificateRequest req = requests.lockById(id).orElseThrow(
            () -> new ResourceNotFoundException("Demande introuvable : " + id));
        if (req.getStatus() != RequestStatus.PENDING) {
            throw new ConflictException("Cette demande a déjà été traitée (" + req.getStatus() + ")");
        }
        return req;
    }
}
