package tn.esprit.medicare.billing.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.medicare.billing.enums.PaymentMethod;

public record PaymentRequest(
        @NotNull(message = "Le mode de paiement est obligatoire (CARD ou CASH)") PaymentMethod method
) {
}
