package tn.esprit.medicare.appointment.dto;

import tn.esprit.medicare.appointment.enums.AppointmentStatus;

import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        Long patientId,
        Long doctorId,
        Long availabilityId,
        LocalDateTime dateTime,
        String reason,
        AppointmentStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean notificationQueued
) {
}
