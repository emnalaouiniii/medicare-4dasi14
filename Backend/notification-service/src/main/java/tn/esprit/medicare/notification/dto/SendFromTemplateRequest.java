package tn.esprit.medicare.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;

/** Envoi d'une notification à partir d'un modèle : les {variables} sont remplacées par "variables". */
public record SendFromTemplateRequest(
        @NotBlank(message = "Le destinataire est obligatoire") String recipientId,
        @Email(message = "Email invalide") String recipientEmail,
        Map<String, String> variables
) {
}
