package tn.esprit.medicare.appointment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record AppointmentTypeRequest(
    @NotBlank @Size(max=100) @Schema(example="Contrôle") String label,
    @NotNull @Min(5) @Max(480) @Schema(example="30") Integer durationMinutes
) {}
