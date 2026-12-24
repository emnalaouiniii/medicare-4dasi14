package tn.esprit.medicare.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailabilityRequest(
        @NotNull(message = "La date est obligatoire")
        @FutureOrPresent(message = "La date ne peut pas être dans le passé")
        @Schema(type = "string", format = "date", example = "2026-12-28") LocalDate date,
        @NotNull(message = "L'heure de début est obligatoire")
        @Schema(type = "string", pattern = "HH:mm", example = "09:00") LocalTime startTime,
        @NotNull(message = "L'heure de fin est obligatoire")
        @Schema(type = "string", pattern = "HH:mm", example = "09:30") LocalTime endTime
) {
}
