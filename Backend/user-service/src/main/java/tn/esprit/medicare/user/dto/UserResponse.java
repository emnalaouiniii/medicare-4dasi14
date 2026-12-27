package tn.esprit.medicare.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.esprit.medicare.user.enums.BloodType;
import tn.esprit.medicare.user.enums.Gender;
import tn.esprit.medicare.user.enums.Role;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Profil renvoyé par l'API (sans le mot de passe). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(
        Long id,
        String keycloakId,
        String firstName,
        String lastName,
        String email,
        String phone,
        Role role,
        LocalDate birthDate,
        Gender gender,
        BloodType bloodType,
        String speciality,
        BigDecimal consultationFee,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        /** URL de la photo de profil (null si pas de photo). */
        String photoUrl
) {
}
