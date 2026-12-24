package tn.esprit.medicare.prescription.dto;

import tn.esprit.medicare.prescription.enums.PrescriptionStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PrescriptionResponse(
        Long id,
        Long patientId,
        Long doctorId,
        Long appointmentId,
        LocalDate issueDate,
        PrescriptionStatus status,
        String notes,
        LocalDateTime dispensedAt,
        List<PrescriptionItemDto> items
) {
}
