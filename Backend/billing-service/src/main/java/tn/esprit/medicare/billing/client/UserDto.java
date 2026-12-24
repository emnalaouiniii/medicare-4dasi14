package tn.esprit.medicare.billing.client;

import java.math.BigDecimal;

/** Champs de l'utilisateur utiles à la facturation (les autres sont ignorés). */
public record UserDto(
        Long id,
        String firstName,
        String lastName,
        String role,
        BigDecimal consultationFee
) {
}
