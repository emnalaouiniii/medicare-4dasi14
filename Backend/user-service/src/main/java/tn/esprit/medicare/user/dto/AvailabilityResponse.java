package tn.esprit.medicare.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.medicare.user.enums.SlotStatus;

import java.time.LocalDate;
import java.time.LocalTime;

/** Créneau renvoyé au client et à appointment-service (OpenFeign). */
public record AvailabilityResponse(
        Long id,
        Long doctorId,
        LocalDate date,
        @Schema(type = "string", example = "09:00") LocalTime startTime,
        @Schema(type = "string", example = "09:30") LocalTime endTime,
        SlotStatus status
) {
}
