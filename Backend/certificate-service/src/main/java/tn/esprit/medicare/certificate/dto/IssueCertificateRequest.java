package tn.esprit.medicare.certificate.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Le médecin accepte la demande et rédige le certificat. */
public record IssueCertificateRequest(
        @NotBlank(message = "Le texte du certificat est obligatoire") @Size(max = 2000) String content,
        @Min(value = 0, message = "Le nombre de jours doit être positif") @Max(value = 365) Integer restDays,
        @Schema(type = "string", format = "date", example = "2027-03-10") LocalDate startDate
) {
}
