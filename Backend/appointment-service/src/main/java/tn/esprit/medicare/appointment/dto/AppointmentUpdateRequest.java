package tn.esprit.medicare.appointment.dto;

import jakarta.validation.constraints.Size;

/** Modification simple : seul le motif change ; pour changer de créneau, annuler puis réserver. */
public record AppointmentUpdateRequest(
        @Size(max = 500) String reason
) {
}
