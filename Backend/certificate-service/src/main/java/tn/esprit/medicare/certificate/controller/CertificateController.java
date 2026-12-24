package tn.esprit.medicare.certificate.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.certificate.entity.Certificate;
import tn.esprit.medicare.certificate.service.CertificateService;

import java.util.List;

@RestController
@RequestMapping("/api/certificates")
@Tag(name = "Certificats", description = "Certificats délivrés (consultation et impression)")
public class CertificateController {

    private final CertificateService service;

    public CertificateController(CertificateService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister les certificats", description = "?patientId=4 ou ?doctorId=3 (optionnels)")
    public List<Certificate> getAll(@RequestParam(required = false) Long patientId,
                                    @RequestParam(required = false) Long doctorId) {
        return service.getCertificates(patientId, doctorId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'un certificat", description = "200, 404")
    public Certificate getById(@PathVariable Long id) {
        return service.getCertificate(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un certificat", description = "La demande repasse à PENDING. 204, 404")
    public void delete(@PathVariable Long id) {
        service.deleteCertificate(id);
    }
}
