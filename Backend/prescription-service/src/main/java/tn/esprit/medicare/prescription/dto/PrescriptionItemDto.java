package tn.esprit.medicare.prescription.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PrescriptionItemDto(
        Long id,
        @NotBlank(message = "Le médicament est obligatoire") @Size(max = 150) String medicationName,
        @NotBlank(message = "La posologie est obligatoire") @Size(max = 150) String dosage,
        @Size(max = 80) String duration
) {
}
