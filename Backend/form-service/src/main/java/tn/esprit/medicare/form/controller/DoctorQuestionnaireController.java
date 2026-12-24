package tn.esprit.medicare.form.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.form.dto.DoctorQuestionnaireRequest;
import tn.esprit.medicare.form.entity.DoctorQuestionnaire;
import tn.esprit.medicare.form.service.DoctorQuestionnaireService;

import java.util.List;

@RestController
@RequestMapping("/api/forms/doctor")
@Tag(name = "Questionnaires médecin", description = "Rempli par le médecin après la consultation")
public class DoctorQuestionnaireController {

    private final DoctorQuestionnaireService service;

    public DoctorQuestionnaireController(DoctorQuestionnaireService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un questionnaire", description = "Vérifie le patient et le médecin dans user-service (OpenFeign). 201, 400, 404")
    public DoctorQuestionnaire create(@Valid @RequestBody DoctorQuestionnaireRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les questionnaires", description = "?patientId=1 ou ?doctorId=2 (optionnels)")
    public List<DoctorQuestionnaire> getAll(@RequestParam(required = false) Long patientId,
                                @RequestParam(required = false) Long doctorId) {
        return service.getAll(patientId, doctorId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'un questionnaire", description = "200, 404")
    public DoctorQuestionnaire getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un questionnaire", description = "200, 400, 404")
    public DoctorQuestionnaire update(@PathVariable Long id, @Valid @RequestBody DoctorQuestionnaireRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un questionnaire", description = "204, 404")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
