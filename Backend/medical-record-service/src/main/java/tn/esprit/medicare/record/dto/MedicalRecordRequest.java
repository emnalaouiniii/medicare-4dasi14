package tn.esprit.medicare.record.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record MedicalRecordRequest(
        @NotNull(message = "Le patient est obligatoire") Long patientId,
        String bloodPressure,
        List<String> antecedents,
        List<String> allergies
) {
}
