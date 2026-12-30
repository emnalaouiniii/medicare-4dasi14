package tn.esprit.medicare.billing.controller;

import tn.esprit.medicare.billing.dto.ServiceRateRequest;
import tn.esprit.medicare.billing.entity.ServiceRate;
import tn.esprit.medicare.billing.service.ServiceRateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/invoices/rates")
@Tag(name = "Tarifs des prestations", description = "Catalogue de référence du médecin. Aucun changement rétroactif sur les actes existants.")
public class ServiceRateController {
    private final ServiceRateService service;

    public ServiceRateController(ServiceRateService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une entrée au catalogue")
    public ServiceRate create(@Valid @RequestBody ServiceRateRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les entrées")
    public List<ServiceRate> list() { return service.list(); }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une entrée")
    public ServiceRate get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une entrée")
    public ServiceRate update(@PathVariable Long id, @Valid @RequestBody ServiceRateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une entrée du catalogue")
    public void delete(@PathVariable Long id) { service.delete(id); }
}
