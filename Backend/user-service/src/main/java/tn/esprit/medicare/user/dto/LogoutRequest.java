package tn.esprit.medicare.user.dto;

import jakarta.validation.constraints.NotBlank;

/** Déconnexion : le refresh token reçu au login, pour fermer la session dans Keycloak. */
public record LogoutRequest(
        @NotBlank(message = "Le refreshToken est obligatoire") String refreshToken
) {
}
