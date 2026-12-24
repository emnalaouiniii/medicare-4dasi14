package tn.esprit.medicare.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.esprit.medicare.notification.enums.Channel;
import tn.esprit.medicare.notification.enums.NotificationType;

public record TemplateRequest(
        @NotBlank(message = "Le code est obligatoire")
        @Pattern(regexp = "^[A-Z0-9_]+$", message = "Code en MAJUSCULES, chiffres et _ (ex. RDV_CONFIRME)") String code,
        @NotNull(message = "Le type est obligatoire") NotificationType type,
        Channel channel,
        @NotBlank(message = "Le sujet est obligatoire") @Size(max = 150) String subject,
        @NotBlank(message = "Le message est obligatoire") @Size(max = 2000) String body
) {
}
