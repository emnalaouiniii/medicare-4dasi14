package tn.esprit.medicare.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Réponse du endpoint token de Keycloak (/realms/medicare/protocol/openid-connect/token). */
public record KeycloakToken(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("refresh_token") String refreshToken,
        @JsonProperty("expires_in") long expiresIn,
        @JsonProperty("token_type") String tokenType
) {
}
