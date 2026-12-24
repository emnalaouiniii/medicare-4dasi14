package tn.esprit.medicare.record.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.record.document.Consultation;
import tn.esprit.medicare.record.document.MedicalRecord;
import tn.esprit.medicare.record.dto.ConsultationRequest;
import tn.esprit.medicare.record.dto.MedicalRecordRequest;
import tn.esprit.medicare.record.dto.MedicalRecordUpdateRequest;
import tn.esprit.medicare.record.service.MedicalRecordService;

import java.util.List;

@RestController
@RequestMapping("/api/medical-records")
@Tag(name = "Dossiers médicaux", description = "Dossier médical et consultations (MongoDB)")
public class MedicalRecordController {

    private final MedicalRecordService service;

    public MedicalRecordController(MedicalRecordService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer le dossier d'un patient", description = "Vérifie le patient dans user-service. 201, 400, 404, 409 déjà existant")
    public MedicalRecord create(@Valid @RequestBody MedicalRecordRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les dossiers")
    public List<MedicalRecord> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'un dossier", description = "200, 404")
    public MedicalRecord getById(@PathVariable String id) {
        return service.getById(id);
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Dossier d'un patient", description = "200, 404")
    public MedicalRecord getByPatient(@PathVariable Long patientId) {
        return service.getByPatient(patientId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier tension, antécédents, allergies", description = "200, 404")
    public MedicalRecord update(@PathVariable String id, @RequestBody MedicalRecordUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un dossier (et ses consultations)", description = "204, 404")
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    // ---------- Consultations ----------

    @PostMapping("/{id}/consultations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une consultation au dossier", description = "Vérifie le médecin dans user-service. 201, 400, 404")
    public Consultation addConsultation(@PathVariable String id, @Valid @RequestBody ConsultationRequest request) {
        return service.addConsultation(id, request);
    }

    @GetMapping("/{id}/consultations")
    @Operation(summary = "Consultations d'un dossier", description = "200, 404")
    public List<Consultation> getConsultations(@PathVariable String id) {
        return service.getConsultations(id);
    }

    @PutMapping("/consultations/{consultationId}")
    @Operation(summary = "Modifier une consultation", description = "200, 400, 404")
    public Consultation updateConsultation(@PathVariable String consultationId,
                                           @Valid @RequestBody ConsultationRequest request) {
        return service.updateConsultation(consultationId, request);
    }

    @DeleteMapping("/consultations/{consultationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une consultation", description = "204, 404")
    public void deleteConsultation(@PathVariable String consultationId) {
        service.deleteConsultation(consultationId);
    }
}
