package tn.esprit.medicare.user.dto;

/** Réponse de l'inscription et de la connexion : tokens JWT délivrés par Keycloak + profil. */
public record AuthResponse(
        String token,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        UserResponse user
) {
}
