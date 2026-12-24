package tn.esprit.medicare.certificate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Le médecin refuse la demande en expliquant pourquoi. */
public record RejectRequest(
        @NotBlank(message = "Le commentaire est obligatoire") @Size(max = 500) String comment
) {
}
