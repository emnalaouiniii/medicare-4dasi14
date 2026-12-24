package tn.esprit.medicare.form.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.form.dto.PatientQuestionnaireRequest;
import tn.esprit.medicare.form.entity.PatientQuestionnaire;
import tn.esprit.medicare.form.service.PatientQuestionnaireService;

import java.util.List;

@RestController
@RequestMapping("/api/forms/patient")
@Tag(name = "Questionnaires patient", description = "Rempli par le patient avant la consultation")
public class PatientQuestionnaireController {

    private final PatientQuestionnaireService service;

    public PatientQuestionnaireController(PatientQuestionnaireService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un questionnaire", description = "Vérifie le patient et le médecin dans user-service (OpenFeign). 201, 400, 404")
    public PatientQuestionnaire create(@Valid @RequestBody PatientQuestionnaireRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les questionnaires", description = "?patientId=1 ou ?doctorId=2 (optionnels)")
    public List<PatientQuestionnaire> getAll(@RequestParam(required = false) Long patientId,
                                @RequestParam(required = false) Long doctorId) {
        return service.getAll(patientId, doctorId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'un questionnaire", description = "200, 404")
    public PatientQuestionnaire getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un questionnaire", description = "200, 400, 404")
    public PatientQuestionnaire update(@PathVariable Long id, @Valid @RequestBody PatientQuestionnaireRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un questionnaire", description = "204, 404")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
