package tn.esprit.medicare.prescription.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.prescription.entity.Prescription;
import tn.esprit.medicare.prescription.enums.PrescriptionStatus;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    List<Prescription> findByPatientIdOrderByIssueDateDesc(Long patientId);

    List<Prescription> findByDoctorIdOrderByIssueDateDesc(Long doctorId);

    List<Prescription> findByStatus(PrescriptionStatus status);
}
