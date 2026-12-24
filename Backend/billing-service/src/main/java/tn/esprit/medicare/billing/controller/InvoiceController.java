package tn.esprit.medicare.billing.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.billing.dto.InvoiceRequest;
import tn.esprit.medicare.billing.dto.InvoiceResponse;
import tn.esprit.medicare.billing.dto.InvoiceUpdateRequest;
import tn.esprit.medicare.billing.dto.PaymentRequest;
import tn.esprit.medicare.billing.enums.InvoiceStatus;
import tn.esprit.medicare.billing.service.InvoiceService;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
@Tag(name = "Factures", description = "Factures et paiements")
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une facture",
            description = "Sans amount, le tarif est lu dans doctor-service (OpenFeign). 201, 400, 404, 409 doublon, 503")
    public InvoiceResponse create(@Valid @RequestBody InvoiceRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les factures", description = "?status=UNPAID (optionnel)")
    public List<InvoiceResponse> getAll(@RequestParam(required = false) InvoiceStatus status) {
        return service.getAll(status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'une facture", description = "200, 404")
    public InvoiceResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Factures d'un patient")
    public List<InvoiceResponse> getByPatient(@PathVariable Long patientId) {
        return service.getByPatient(patientId);
    }

    @GetMapping("/doctor/{doctorId}")
    @Operation(summary = "Factures d'un médecin")
    public List<InvoiceResponse> getByDoctor(@PathVariable Long doctorId) {
        return service.getByDoctor(doctorId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le montant d'une facture impayée", description = "200, 400, 404, 409")
    public InvoiceResponse update(@PathVariable Long id, @Valid @RequestBody InvoiceUpdateRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Payer une facture", description = "200, 400, 404, 409 si déjà payée ou annulée")
    public InvoiceResponse pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest request) {
        return service.pay(id, request);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Annuler une facture impayée", description = "200, 404, 409")
    public InvoiceResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une facture non payée", description = "204, 404, 409")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
