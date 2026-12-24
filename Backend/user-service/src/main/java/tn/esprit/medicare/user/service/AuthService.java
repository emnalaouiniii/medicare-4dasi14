package tn.esprit.medicare.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.user.dto.AuthResponse;
import tn.esprit.medicare.user.dto.KeycloakToken;
import tn.esprit.medicare.user.dto.LoginRequest;
import tn.esprit.medicare.user.dto.SignupRequest;
import tn.esprit.medicare.user.dto.UserResponse;
import tn.esprit.medicare.user.entity.User;
import tn.esprit.medicare.user.enums.Role;
import tn.esprit.medicare.user.exception.BadRequestException;
import tn.esprit.medicare.user.exception.ConflictException;
import tn.esprit.medicare.user.exception.UnauthorizedException;
import tn.esprit.medicare.user.mapper.UserMapper;
import tn.esprit.medicare.user.repository.UserRepository;
import tn.esprit.medicare.user.security.JwtService;
import tn.esprit.medicare.user.security.KeycloakClient;

/**
 * Inscription, connexion et déconnexion avec Keycloak :
 * - sign up : compte créé dans Keycloak (mot de passe + rôle) ET profil enregistré dans MySQL ;
 * - login   : Keycloak vérifie email + mot de passe et renvoie le token JWT ;
 * - logout  : la session Keycloak est fermée.
 */
@Service
@Transactional
public class AuthService {

    private final UserRepository repository;
    private final KeycloakClient keycloak;
    private final JwtService jwtService;
    private final UserMapper mapper;

    public AuthService(UserRepository repository, KeycloakClient keycloak, JwtService jwtService, UserMapper mapper) {
        this.repository = repository;
        this.keycloak = keycloak;
        this.jwtService = jwtService;
        this.mapper = mapper;
    }

    public AuthResponse signup(SignupRequest r) {
        String email = r.email().trim().toLowerCase();
        if (repository.existsByEmail(email)) {
            throw new ConflictException("L'email " + email + " est déjà utilisé");
        }
        if (r.role() == Role.DOCTOR && (r.speciality() == null || r.speciality().isBlank() || r.consultationFee() == null)) {
            throw new BadRequestException("Un médecin doit renseigner sa spécialité (speciality) et son tarif (consultationFee)");
        }
        // 1) Compte Keycloak (mot de passe + rôle)
        String keycloakId = keycloak.createUser(email, r.firstName(), r.lastName(), r.password());
        try {
            keycloak.assignRole(keycloakId, r.role().name());
            // 2) Profil dans la base MySQL
            User u = new User();
            u.setKeycloakId(keycloakId);
            u.setFirstName(r.firstName());
            u.setLastName(r.lastName());
            u.setEmail(email);
            u.setPhone(r.phone());
            u.setRole(r.role());
            if (r.role() == Role.PATIENT) {
                u.setBirthDate(r.birthDate());
                u.setGender(r.gender());
                u.setBloodType(r.bloodType());
            } else {
                u.setSpeciality(r.speciality());
                u.setConsultationFee(r.consultationFee());
            }
            User saved = repository.saveAndFlush(u);
            // 3) Connexion directe : on renvoie le token Keycloak
            return toAuth(keycloak.login(email, r.password()), saved);
        } catch (RuntimeException e) {
            // Compensation : pas de compte Keycloak sans profil en base
            keycloak.deleteUser(keycloakId);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        String email = r.email().trim().toLowerCase();
        KeycloakToken token = keycloak.login(email, r.password());
        User u = repository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Compte Keycloak sans profil dans la base MediCare"));
        return toAuth(token, u);
    }

    public void logout(String refreshToken) {
        keycloak.logout(refreshToken);
    }

    /** Profil de l'utilisateur à partir du token (vérifié par Keycloak). */
    @Transactional(readOnly = true)
    public UserResponse me(String authorization) {
        String email = jwtService.emailFromAuthorization(authorization);
        return repository.findByEmail(email)
                .map(mapper::toResponse)
                .orElseThrow(() -> new UnauthorizedException("Utilisateur du token introuvable"));
    }

    private AuthResponse toAuth(KeycloakToken t, User u) {
        return new AuthResponse(t.accessToken(), t.refreshToken(), "Bearer", t.expiresIn() * 1000, mapper.toResponse(u));
    }
}
