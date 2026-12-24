package tn.esprit.medicare.billing.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.billing.entity.Invoice;
import tn.esprit.medicare.billing.enums.InvoiceStatus;

import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    boolean existsByAppointmentId(Long appointmentId);

    List<Invoice> findByPatientIdOrderByIssueDateDesc(Long patientId);

    List<Invoice> findByDoctorIdOrderByIssueDateDesc(Long doctorId);

    List<Invoice> findByStatusOrderByIssueDateDesc(InvoiceStatus status);
}
