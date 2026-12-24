package tn.esprit.medicare.user.security;

import org.springframework.stereotype.Service;
import tn.esprit.medicare.user.exception.UnauthorizedException;

import java.util.Map;

/** Vérifie un token JWT délivré par Keycloak et renvoie l'email de l'utilisateur. */
@Service
public class JwtService {

    private final KeycloakClient keycloak;

    public JwtService(KeycloakClient keycloak) {
        this.keycloak = keycloak;
    }

    /** Lit "Authorization: Bearer <token>", demande à Keycloak si le token est valide, renvoie l'email. */
    public String emailFromAuthorization(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new UnauthorizedException("En-tête Authorization manquant (format : Bearer <token>)");
        }
        Map<String, Object> info = keycloak.userInfo(authorization.substring(7));
        Object email = info.get("email");
        if (email == null) {
            throw new UnauthorizedException("Token sans email");
        }
        return email.toString();
    }
}
