package tn.esprit.medicare.certificate.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.certificate.dto.CertificateRequestCreate;
import tn.esprit.medicare.certificate.dto.CertificateRequestUpdate;
import tn.esprit.medicare.certificate.dto.IssueCertificateRequest;
import tn.esprit.medicare.certificate.dto.RejectRequest;
import tn.esprit.medicare.certificate.entity.Certificate;
import tn.esprit.medicare.certificate.entity.CertificateRequest;
import tn.esprit.medicare.certificate.enums.RequestStatus;
import tn.esprit.medicare.certificate.service.CertificateService;

import java.util.List;

@RestController
@RequestMapping("/api/certificates/requests")
@Tag(name = "Demandes de certificat", description = "Le patient demande, le médecin délivre ou refuse")
public class CertificateRequestController {

    private final CertificateService service;

    public CertificateRequestController(CertificateService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Demander un certificat (patient)", description = "Vérifie le patient et le médecin dans user-service (OpenFeign). 201, 400, 404")
    public CertificateRequest create(@Valid @RequestBody CertificateRequestCreate request) {
        return service.createRequest(request);
    }

    @GetMapping
    @Operation(summary = "Lister les demandes", description = "?patientId=4 ou ?doctorId=3, et ?status=PENDING (optionnels)")
    public List<CertificateRequest> getAll(@RequestParam(required = false) Long patientId,
                                           @RequestParam(required = false) Long doctorId,
                                           @RequestParam(required = false) RequestStatus status) {
        return service.getRequests(patientId, doctorId, status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'une demande", description = "200, 404")
    public CertificateRequest getById(@PathVariable Long id) {
        return service.getRequest(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le type et le motif de sa demande en attente")
    public CertificateRequest update(@PathVariable Long id,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CertificateRequestUpdate request) {
        return service.updateRequest(id, authorization, request);
    }

    @PostMapping("/{id}/issue")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Délivrer le certificat (médecin)", description = "Crée le certificat, demande -> APPROVED. 201, 400, 404, 409 déjà traitée")
    public Certificate issue(@PathVariable Long id, @Valid @RequestBody IssueCertificateRequest request) {
        return service.issue(id, request);
    }

    @PatchMapping("/{id}/reject")
    @Operation(summary = "Refuser la demande (médecin)", description = "Demande -> REJECTED avec commentaire. 200, 400, 404, 409")
    public CertificateRequest reject(@PathVariable Long id, @Valid @RequestBody RejectRequest request) {
        return service.reject(id, request.comment());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une demande", description = "204, 404, 409 si un certificat a été délivré")
    public void delete(@PathVariable Long id) {
        service.deleteRequest(id);
    }
}
