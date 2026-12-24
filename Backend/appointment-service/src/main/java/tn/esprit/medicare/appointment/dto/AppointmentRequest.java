package tn.esprit.medicare.appointment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Réservation : le patient choisit un créneau libre d'un médecin. */
public record AppointmentRequest(
        @NotNull(message = "Le patient est obligatoire") Long patientId,
        @NotNull(message = "Le médecin est obligatoire") Long doctorId,
        @NotNull(message = "Le créneau est obligatoire") Long availabilityId,
        @Size(max = 500) String reason
) {
}
