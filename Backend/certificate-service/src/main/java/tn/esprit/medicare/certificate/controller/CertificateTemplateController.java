package tn.esprit.medicare.certificate.controller;

import tn.esprit.medicare.certificate.dto.CertificateTemplateRequest;
import tn.esprit.medicare.certificate.entity.CertificateTemplate;
import tn.esprit.medicare.certificate.service.CertificateTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/certificates/templates")
@Tag(name = "Modèles de certificat", description = "Catalogue de référence du médecin. Aucun changement rétroactif sur les actes existants.")
public class CertificateTemplateController {
    private final CertificateTemplateService service;

    public CertificateTemplateController(CertificateTemplateService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une entrée au catalogue")
    public CertificateTemplate create(@Valid @RequestBody CertificateTemplateRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les entrées")
    public List<CertificateTemplate> list() { return service.list(); }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une entrée")
    public CertificateTemplate get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une entrée")
    public CertificateTemplate update(@PathVariable Long id, @Valid @RequestBody CertificateTemplateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une entrée du catalogue")
    public void delete(@PathVariable Long id) { service.delete(id); }
}
