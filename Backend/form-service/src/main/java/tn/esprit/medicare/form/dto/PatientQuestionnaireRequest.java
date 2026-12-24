package tn.esprit.medicare.form.dto;

import jakarta.validation.constraints.*;

public record PatientQuestionnaireRequest(
        @NotNull(message = "Le patient est obligatoire") Long patientId,
        @NotNull(message = "Le médecin est obligatoire") Long doctorId,
        Long appointmentId,
        @NotBlank(message = "Les symptômes sont obligatoires") @Size(max = 1000) String symptoms,
        @Size(max = 100) String symptomDuration,
        @Min(value = 0, message = "La douleur va de 0 à 10") @Max(value = 10, message = "La douleur va de 0 à 10") Integer painLevel,
        @Size(max = 500) String currentTreatments,
        @Size(max = 500) String allergies,
        @Size(max = 1000) String comments
) {
}
