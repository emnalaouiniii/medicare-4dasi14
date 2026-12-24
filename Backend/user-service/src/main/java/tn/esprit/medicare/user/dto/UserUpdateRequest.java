package tn.esprit.medicare.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import tn.esprit.medicare.user.enums.BloodType;
import tn.esprit.medicare.user.enums.Gender;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Modification du profil (l'email, le rôle et le mot de passe ne changent pas ici). */
public record UserUpdateRequest(
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 50) String firstName,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 50) String lastName,
        @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "Numéro de téléphone invalide") String phone,
        @Past(message = "La date de naissance doit être dans le passé")
        @Schema(type = "string", format = "date", example = "2000-05-10") LocalDate birthDate,
        Gender gender,
        BloodType bloodType,
        @Size(max = 80) String speciality,
        @DecimalMin(value = "0.0", inclusive = false, message = "Le tarif doit être positif") BigDecimal consultationFee
) {
}
