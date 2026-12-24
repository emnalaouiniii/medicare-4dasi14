package tn.esprit.medicare.prescription.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.prescription.dto.PrescriptionRequest;
import tn.esprit.medicare.prescription.dto.PrescriptionResponse;
import tn.esprit.medicare.prescription.enums.PrescriptionStatus;
import tn.esprit.medicare.prescription.service.PrescriptionService;

import java.util.List;

@RestController
@RequestMapping("/api/prescriptions")
@Tag(name = "Ordonnances", description = "Rédaction et délivrance des ordonnances")
public class PrescriptionController {

    private final PrescriptionService service;

    public PrescriptionController(PrescriptionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Rédiger une ordonnance", description = "Vérifie le patient (OpenFeign). 201, 400, 404, 503")
    public PrescriptionResponse create(@Valid @RequestBody PrescriptionRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les ordonnances", description = "?doctorId=1 ou ?status=ISSUED (optionnels)")
    public List<PrescriptionResponse> getAll(@RequestParam(required = false) Long doctorId,
                                             @RequestParam(required = false) PrescriptionStatus status) {
        return service.getAll(doctorId, status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'une ordonnance", description = "200, 404")
    public PrescriptionResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Ordonnances d'un patient")
    public List<PrescriptionResponse> getByPatient(@PathVariable Long patientId) {
        return service.getByPatient(patientId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une ordonnance non délivrée", description = "200, 400, 404, 409 si délivrée")
    public PrescriptionResponse update(@PathVariable Long id, @Valid @RequestBody PrescriptionRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/dispense")
    @Operation(summary = "Délivrer (pharmacien)", description = "200, 404, 409 si déjà délivrée")
    public PrescriptionResponse dispense(@PathVariable Long id) {
        return service.dispense(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une ordonnance non délivrée", description = "204, 404, 409")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
