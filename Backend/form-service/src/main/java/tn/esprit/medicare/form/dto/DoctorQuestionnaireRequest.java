package tn.esprit.medicare.form.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record DoctorQuestionnaireRequest(
        @NotNull(message = "Le médecin est obligatoire") Long doctorId,
        @NotNull(message = "Le patient est obligatoire") Long patientId,
        Long appointmentId,
        @Size(max = 1000) String examination,
        @NotBlank(message = "Le diagnostic est obligatoire") @Size(max = 500) String diagnosis,
        @Size(max = 1000) String treatmentPlan,
        @Size(max = 1000) String recommendations,
        boolean followUpRequired,
        @Schema(type = "string", format = "date", example = "2027-01-15") LocalDate followUpDate
) {
}
