package tn.esprit.medicare.user.controller;

import tn.esprit.medicare.user.service.AuthService;
import tn.esprit.medicare.user.exception.ProfileAccessDenied;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.medicare.user.dto.PhotoFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.user.dto.AvailabilityRequest;
import tn.esprit.medicare.user.dto.AvailabilityResponse;
import tn.esprit.medicare.user.dto.UserResponse;
import tn.esprit.medicare.user.dto.UserUpdateRequest;
import tn.esprit.medicare.user.enums.Role;
import tn.esprit.medicare.user.service.AvailabilityService;
import tn.esprit.medicare.user.service.UserService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Utilisateurs", description = "Patients et médecins (création : POST /api/auth/signup)")
public class UserController {

    private final AuthService authService;
    private final UserService userService;

    private void requireOwner(String authorization, Long id) {
        if (!id.equals(authService.me(authorization).id())) throw new ProfileAccessDenied();
    }
    private final AvailabilityService availabilityService;

    public UserController(AuthService authService, UserService userService, AvailabilityService availabilityService) {
        this.authService = authService;
        this.userService = userService;
        this.availabilityService = availabilityService;
    }

    @GetMapping
    @Operation(summary = "Lister les utilisateurs", description = "?role=DOCTOR ou ?role=PATIENT, et ?speciality=Cardiologie pour les médecins")
    public List<UserResponse> getAll(@RequestParam(required = false) Role role,
                                     @RequestParam(required = false) String speciality) {
        return userService.getAll(role, speciality);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'un utilisateur", description = "Utilisé par billing-service pour le tarif. 200, 404")
    public UserResponse getById(@PathVariable Long id) {
        return userService.getById(id);
    }

    @GetMapping("/{id}/exists")
    @Operation(summary = "Vérifier l'existence d'un utilisateur",
            description = "?role=PATIENT ou ?role=DOCTOR (optionnel). Réponse légère pour les autres microservices")
    public boolean exists(@PathVariable Long id, @RequestParam(required = false) Role role) {
        return userService.exists(id, role);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un profil", description = "200, 400, 404")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request,
            @RequestHeader("Authorization") String authorization) {
        requireOwner(authorization, id);
        return userService.update(id, request);
    }

    @PutMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Ajouter / changer la photo de profil",
            description = "multipart/form-data, champ 'file' : JPEG, PNG ou WebP, 2 Mo max. 200, 400, 404")
    public UserResponse setPhoto(@PathVariable Long id, @RequestParam("file") MultipartFile file,
            @RequestHeader("Authorization") String authorization) {
        requireOwner(authorization, id);
        return userService.setPhoto(id, file);
    }

    @GetMapping("/{id}/photo")
    @Operation(summary = "Photo de profil (image)", description = "Renvoie l'image. 200, 404 si pas de photo")
    public ResponseEntity<byte[]> getPhoto(@PathVariable Long id) {
        PhotoFile photo = userService.getPhoto(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(30)).cachePublic())
                .body(photo.bytes());
    }

    @DeleteMapping("/{id}/photo")
    @Operation(summary = "Supprimer la photo de profil", description = "200, 404")
    public UserResponse deletePhoto(@PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        requireOwner(authorization, id);
        return userService.deletePhoto(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un utilisateur (et ses créneaux s'il est médecin)", description = "204, 404")
    public void delete(@PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        requireOwner(authorization, id);
        userService.delete(id);
    }

    // ---------- Créneaux d'un médecin ----------

    @PostMapping("/{doctorId}/availabilities")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un créneau à un médecin", description = "201, 400 (pas médecin, heures), 404, 409 chevauchement")
    public AvailabilityResponse addSlot(@PathVariable Long doctorId, @Valid @RequestBody AvailabilityRequest request) {
        return availabilityService.create(doctorId, request);
    }

    @GetMapping("/{doctorId}/availabilities")
    @Operation(summary = "Créneaux d'un médecin", description = "?date=2026-12-28&onlyFree=true (optionnels)")
    public List<AvailabilityResponse> getSlots(
            @PathVariable Long doctorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "false") boolean onlyFree) {
        return availabilityService.getByDoctor(doctorId, date, onlyFree);
    }
}
