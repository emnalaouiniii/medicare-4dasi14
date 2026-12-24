package tn.esprit.medicare.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.medicare.notification.enums.Channel;
import tn.esprit.medicare.notification.enums.NotificationType;

public record NotificationRequest(
        @NotBlank(message = "Le destinataire est obligatoire") String recipientId,
        @Email(message = "Email invalide") String recipientEmail,
        @NotNull(message = "Le type est obligatoire") NotificationType type,
        Channel channel,
        @NotBlank(message = "Le sujet est obligatoire") @Size(max = 150) String subject,
        @NotBlank(message = "Le message est obligatoire") @Size(max = 2000) String message
) {
}
