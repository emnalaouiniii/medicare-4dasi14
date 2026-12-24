package tn.esprit.medicare.certificate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.certificate.entity.CertificateRequest;
import tn.esprit.medicare.certificate.enums.RequestStatus;

import java.util.List;

public interface CertificateRequestRepository extends JpaRepository<CertificateRequest, Long> {

    List<CertificateRequest> findByPatientIdOrderByRequestedAtDesc(Long patientId);

    List<CertificateRequest> findByDoctorIdOrderByRequestedAtDesc(Long doctorId);

    List<CertificateRequest> findByDoctorIdAndStatusOrderByRequestedAtAsc(Long doctorId, RequestStatus status);

    List<CertificateRequest> findByStatusOrderByRequestedAtAsc(RequestStatus status);
}
