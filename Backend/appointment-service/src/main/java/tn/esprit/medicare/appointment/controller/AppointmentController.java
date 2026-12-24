package tn.esprit.medicare.appointment.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.appointment.dto.AppointmentRequest;
import tn.esprit.medicare.appointment.dto.AppointmentResponse;
import tn.esprit.medicare.appointment.dto.AppointmentUpdateRequest;
import tn.esprit.medicare.appointment.entity.AppointmentHistory;
import tn.esprit.medicare.appointment.enums.AppointmentStatus;
import tn.esprit.medicare.appointment.service.AppointmentService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@Tag(name = "Rendez-vous", description = "Réservation, annulation et suivi des rendez-vous")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Réserver un rendez-vous",
            description = "Vérifie le patient, le médecin et le créneau dans user-service (OpenFeign). 201, 400, 404, 409 créneau pris, 503 service indisponible")
    public AppointmentResponse book(@Valid @RequestBody AppointmentRequest request) {
        return service.book(request);
    }

    @GetMapping
    @Operation(summary = "Lister les rendez-vous", description = "?status=CONFIRMED (optionnel)")
    public List<AppointmentResponse> getAll(@RequestParam(required = false) AppointmentStatus status) {
        return service.getAll(status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'un rendez-vous", description = "200, 404")
    public AppointmentResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Historique d'un patient")
    public List<AppointmentResponse> getByPatient(@PathVariable Long patientId) {
        return service.getByPatient(patientId);
    }

    @GetMapping("/doctor/{doctorId}")
    @Operation(summary = "Agenda d'un médecin", description = "?date=2026-12-15 (optionnel)")
    public List<AppointmentResponse> getByDoctor(
            @PathVariable Long doctorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.getByDoctor(doctorId, date);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le motif", description = "200, 404, 409 si annulé ou terminé")
    public AppointmentResponse update(@PathVariable Long id, @Valid @RequestBody AppointmentUpdateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Annuler", description = "Libère le créneau dans user-service. 200, 404, 409")
    public AppointmentResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @PatchMapping("/{id}/complete")
    @Operation(summary = "Marquer comme terminé", description = "200, 404, 409")
    public AppointmentResponse complete(@PathVariable Long id) {
        return service.complete(id);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Historique des statuts d'un rendez-vous", description = "200, 404")
    public List<AppointmentHistory> history(@PathVariable Long id) {
        return service.getHistory(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un rendez-vous", description = "204, 404")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
