package tn.esprit.medicare.certificate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.certificate.entity.Certificate;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    List<Certificate> findByPatientIdOrderByIssuedAtDesc(Long patientId);

    List<Certificate> findByDoctorIdOrderByIssuedAtDesc(Long doctorId);

    Optional<Certificate> findByRequest_Id(Long requestId);
}
