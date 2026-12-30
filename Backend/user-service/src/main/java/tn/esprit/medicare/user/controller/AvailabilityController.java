package tn.esprit.medicare.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.user.dto.AvailabilityResponse;
import tn.esprit.medicare.user.dto.AvailabilityRequest;
import tn.esprit.medicare.user.service.AuthService;
import jakarta.validation.Valid;
import tn.esprit.medicare.user.service.AvailabilityService;

@RestController
@RequestMapping("/api/availabilities")
@Tag(name = "Créneaux", description = "Lecture, réservation et libération d'un créneau (utilisé par appointment-service)")
public class AvailabilityController {

    private final AvailabilityService service;

    private final AuthService auth;

    public AvailabilityController(AvailabilityService service, AuthService auth) {
        this.auth = auth;
        this.service = service;
    }

    @PutMapping("/{slotId}")
    @Operation(summary = "Modifier mon créneau libre", description = "Médecin propriétaire. 409 si réservé ou en chevauchement.")
    public AvailabilityResponse update(@PathVariable Long slotId,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) @RequestHeader("Authorization") String token,
            @Valid @RequestBody AvailabilityRequest request) {
        return service.update(slotId, auth.me(token).id(), request);
    }

    @GetMapping("/{slotId}")
    @Operation(summary = "Détails d'un créneau", description = "200, 404")
    public AvailabilityResponse getSlot(@PathVariable Long slotId) {
        return service.getById(slotId);
    }

    @PatchMapping("/{slotId}/book")
    @Operation(summary = "Réserver un créneau", description = "Appelé par appointment-service. 200, 404, 409 si déjà réservé")
    public AvailabilityResponse book(@PathVariable Long slotId) {
        return service.book(slotId);
    }

    @PatchMapping("/{slotId}/release")
    @Operation(summary = "Libérer un créneau", description = "Appelé à l'annulation d'un rendez-vous. 200, 404")
    public AvailabilityResponse release(@PathVariable Long slotId) {
        return service.release(slotId);
    }

    @DeleteMapping("/{slotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un créneau libre", description = "204, 404, 409 si réservé")
    public void delete(@PathVariable Long slotId) {
        service.delete(slotId);
    }
}
