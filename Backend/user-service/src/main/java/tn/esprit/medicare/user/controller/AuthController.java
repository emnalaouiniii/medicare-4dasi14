package tn.esprit.medicare.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.user.dto.AuthResponse;
import tn.esprit.medicare.user.dto.LoginRequest;
import tn.esprit.medicare.user.dto.LogoutRequest;
import tn.esprit.medicare.user.dto.SignupRequest;
import tn.esprit.medicare.user.dto.UserResponse;
import tn.esprit.medicare.user.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Inscription, connexion et déconnexion avec Keycloak (token JWT)")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscription d'un patient ou d'un médecin",
            description = "Crée le compte dans Keycloak (mot de passe + rôle) et le profil dans MySQL, renvoie le token JWT. 201, 400, 409")
    public AuthResponse signup(@Valid @RequestBody SignupRequest request) {
        return service.signup(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Connexion", description = "Keycloak vérifie email + mot de passe et renvoie le token JWT. 200, 400, 401")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Déconnexion", description = "Ferme la session dans Keycloak (refreshToken reçu au login). 204, 401")
    public void logout(@Valid @RequestBody LogoutRequest request) {
        service.logout(request.refreshToken());
    }

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté",
            description = "En-tête Authorization : Bearer <token> (copié depuis login), vérifié par Keycloak. 200, 401")
    public UserResponse me(@Parameter(description = "Bearer <token>")
                           @RequestHeader("Authorization") String authorization) {
        return service.me(authorization);
    }
}
