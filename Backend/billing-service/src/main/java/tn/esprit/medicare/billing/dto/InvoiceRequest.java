package tn.esprit.medicare.billing.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** amount est optionnel : s'il est absent, on prend le tarif du médecin. */
public record InvoiceRequest(
        @NotNull(message = "Le patient est obligatoire") Long patientId,
        @NotNull(message = "Le médecin est obligatoire") Long doctorId,
        @NotNull(message = "Le rendez-vous est obligatoire") Long appointmentId,
        @DecimalMin(value = "0.0", inclusive = false, message = "Le montant doit être positif") BigDecimal amount
) {
}
