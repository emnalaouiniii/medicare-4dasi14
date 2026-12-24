package tn.esprit.medicare.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import tn.esprit.medicare.user.enums.BloodType;
import tn.esprit.medicare.user.enums.Gender;
import tn.esprit.medicare.user.enums.Role;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Inscription. Patient : birthDate/gender/bloodType ; médecin : speciality + consultationFee obligatoires. */
public record SignupRequest(
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 50) String firstName,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 50) String lastName,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") String email,
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 6, message = "Le mot de passe doit contenir au moins 6 caractères") String password,
        @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "Numéro de téléphone invalide") String phone,
        @NotNull(message = "Le rôle est obligatoire (PATIENT ou DOCTOR)") Role role,
        @Past(message = "La date de naissance doit être dans le passé")
        @Schema(type = "string", format = "date", example = "2000-05-10") LocalDate birthDate,
        Gender gender,
        BloodType bloodType,
        @Size(max = 80) String speciality,
        @DecimalMin(value = "0.0", inclusive = false, message = "Le tarif doit être positif") BigDecimal consultationFee
) {
}
