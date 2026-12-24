package tn.esprit.medicare.prescription.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PrescriptionRequest(
        @NotNull(message = "Le patient est obligatoire") Long patientId,
        @NotNull(message = "Le médecin est obligatoire") Long doctorId,
        Long appointmentId,
        @Size(max = 1000) String notes,
        @NotEmpty(message = "L'ordonnance doit contenir au moins un médicament") List<@Valid PrescriptionItemDto> items
) {
}
