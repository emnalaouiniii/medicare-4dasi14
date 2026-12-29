package tn.esprit.medicare.billing.dto;

import tn.esprit.medicare.billing.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceResponse(
        Long id,
        Long patientId,
        Long doctorId,
        Long appointmentId,
        BigDecimal amount,
        LocalDate issueDate,
        InvoiceStatus status,
        PaymentDto payment,
        boolean notificationQueued
) {
}
