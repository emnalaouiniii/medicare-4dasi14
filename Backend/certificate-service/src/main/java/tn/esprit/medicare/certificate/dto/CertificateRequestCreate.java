package tn.esprit.medicare.certificate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.medicare.certificate.enums.CertificateType;

/** Demande de certificat (envoyée par le patient). */
public record CertificateRequestCreate(
        @NotNull(message = "Le patient est obligatoire") Long patientId,
        @NotNull(message = "Le médecin est obligatoire") Long doctorId,
        Long appointmentId,
        @NotNull(message = "Le type est obligatoire (MEDICAL, ARRET_TRAVAIL, APTITUDE_SPORT, PRESENCE)") CertificateType type,
        @NotBlank(message = "Le motif est obligatoire") @Size(max = 500) String reason
) {
}
