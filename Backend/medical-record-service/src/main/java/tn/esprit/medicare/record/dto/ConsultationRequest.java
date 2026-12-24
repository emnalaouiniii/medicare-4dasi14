package tn.esprit.medicare.record.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ConsultationRequest(
        Long appointmentId,
        @NotNull(message = "Le médecin est obligatoire") Long doctorId,
        @Schema(type = "string", example = "2026-12-28T09:00:00") LocalDateTime date,
        @NotBlank(message = "Le diagnostic est obligatoire") String diagnosis,
        String notes
) {
}
