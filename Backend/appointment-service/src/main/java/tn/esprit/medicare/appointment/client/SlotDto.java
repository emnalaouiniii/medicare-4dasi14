package tn.esprit.medicare.appointment.client;

import java.time.LocalDate;
import java.time.LocalTime;

/** Créneau tel que renvoyé par user-service. */
public record SlotDto(
        Long id,
        Long doctorId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        String status
) {
}
