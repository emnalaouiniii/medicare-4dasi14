package tn.esprit.medicare.appointment.controller;

import tn.esprit.medicare.appointment.dto.AppointmentTypeRequest;
import tn.esprit.medicare.appointment.entity.AppointmentType;
import tn.esprit.medicare.appointment.service.AppointmentTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/appointments/types")
@Tag(name = "Types de rendez-vous", description = "Catalogue de référence du médecin. Aucun changement rétroactif sur les actes existants.")
public class AppointmentTypeController {
    private final AppointmentTypeService service;

    public AppointmentTypeController(AppointmentTypeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une entrée au catalogue")
    public AppointmentType create(@Valid @RequestBody AppointmentTypeRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les entrées")
    public List<AppointmentType> list() { return service.list(); }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une entrée")
    public AppointmentType get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une entrée")
    public AppointmentType update(@PathVariable Long id, @Valid @RequestBody AppointmentTypeRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une entrée du catalogue")
    public void delete(@PathVariable Long id) { service.delete(id); }
}
