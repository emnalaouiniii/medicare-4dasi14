package tn.esprit.medicare.billing.dto;

import tn.esprit.medicare.billing.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentDto(
        Long id,
        PaymentMethod method,
        BigDecimal amount,
        LocalDateTime paidAt
) {
}
