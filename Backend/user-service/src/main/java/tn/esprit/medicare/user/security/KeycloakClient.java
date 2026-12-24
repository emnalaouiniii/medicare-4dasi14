package tn.esprit.medicare.user.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tn.esprit.medicare.user.dto.KeycloakToken;
import tn.esprit.medicare.user.exception.ConflictException;
import tn.esprit.medicare.user.exception.UnauthorizedException;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Appels REST vers Keycloak :
 * - API d'administration (compte de service "user-service") : créer / supprimer un compte, donner un rôle ;
 * - endpoint token (client "medicare-app") : login email + mot de passe -> JWT ;
 * - logout : fermer la session Keycloak.
 */
@Component
public class KeycloakClient {

    private final RestClient http = RestClient.create();
    private final String url;
    private final String realm;
    private final String clientId;
    private final String adminClientId;
    private final String adminClientSecret;

    public KeycloakClient(@Value("${keycloak.url}") String url,
                          @Value("${keycloak.realm}") String realm,
                          @Value("${keycloak.client-id}") String clientId,
                          @Value("${keycloak.admin-client-id}") String adminClientId,
                          @Value("${keycloak.admin-client-secret}") String adminClientSecret) {
        this.url = url;
        this.realm = realm;
        this.clientId = clientId;
        this.adminClientId = adminClientId;
        this.adminClientSecret = adminClientSecret;
    }

    // ---------------------------------------------------------- login / logout

    /** Login : grant_type=password -> access token JWT + refresh token. 401 si identifiants faux. */
    public KeycloakToken login(String email, String password) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", clientId);
        form.add("username", email);
        form.add("password", password);
        form.add("scope", "openid");
        try {
            return http.post().uri(tokenUrl()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form).retrieve().body(KeycloakToken.class);
        } catch (HttpClientErrorException e) {
            throw new UnauthorizedException("Email ou mot de passe incorrect");
        }
    }

    /** Logout : invalide la session Keycloak liée au refresh token. */
    public void logout(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("refresh_token", refreshToken);
        try {
            http.post().uri(url + "/realms/" + realm + "/protocol/openid-connect/logout")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw new UnauthorizedException("Session déjà fermée ou refresh token invalide");
        }
    }

    /** Vérifie un access token auprès de Keycloak (userinfo) et renvoie ses informations (email...). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> userInfo(String accessToken) {
        try {
            return http.get().uri(url + "/realms/" + realm + "/protocol/openid-connect/userinfo")
                    .header("Authorization", "Bearer " + accessToken).retrieve().body(Map.class);
        } catch (HttpClientErrorException e) {
            throw new UnauthorizedException("Token invalide ou expiré");
        }
    }

    // ---------------------------------------------------------- administration

    /** Crée le compte dans Keycloak (username = email) et renvoie son identifiant. 409 si l'email existe déjà. */
    public String createUser(String email, String firstName, String lastName, String password) {
        Map<String, Object> user = Map.of(
                "username", email,
                "email", email,
                "firstName", firstName,
                "lastName", lastName,
                "enabled", true,
                "emailVerified", true,
                "credentials", List.of(Map.of("type", "password", "value", password, "temporary", false)));
        try {
            ResponseEntity<Void> res = http.post().uri(adminUrl() + "/users")
                    .header("Authorization", "Bearer " + adminToken())
                    .contentType(MediaType.APPLICATION_JSON).body(user).retrieve().toBodilessEntity();
            URI location = res.getHeaders().getLocation();
            String path = location.getPath();
            return path.substring(path.lastIndexOf('/') + 1);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatusCode.valueOf(409))) {
                throw new ConflictException("Un compte Keycloak existe déjà pour " + email);
            }
            throw e;
        }
    }

    /** Donne le rôle de realm PATIENT ou DOCTOR au compte. */
    public void assignRole(String keycloakId, String role) {
        String token = adminToken();
        Map<?, ?> roleRepresentation = http.get().uri(adminUrl() + "/roles/" + role)
                .header("Authorization", "Bearer " + token).retrieve().body(Map.class);
        http.post().uri(adminUrl() + "/users/" + keycloakId + "/role-mappings/realm")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).body(List.of(roleRepresentation)).retrieve().toBodilessEntity();
    }

    /** Supprime le compte Keycloak (suppression d'un utilisateur, ou annulation d'une inscription ratée). */
    public void deleteUser(String keycloakId) {
        try {
            http.delete().uri(adminUrl() + "/users/" + keycloakId)
                    .header("Authorization", "Bearer " + adminToken()).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ignored) {
            // déjà supprimé
        }
    }

    /** Token du compte de service "user-service" (grant_type=client_credentials). */
    private String adminToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", adminClientId);
        form.add("client_secret", adminClientSecret);
        KeycloakToken t = http.post().uri(tokenUrl()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form).retrieve().body(KeycloakToken.class);
        return t.accessToken();
    }

    private String tokenUrl() {
        return url + "/realms/" + realm + "/protocol/openid-connect/token";
    }

    private String adminUrl() {
        return url + "/admin/realms/" + realm;
    }
}
